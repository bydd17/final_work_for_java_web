package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.common.PageResult;
import com.example.homework.domain.Clazz;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.Role;
import com.example.homework.domain.enums.UserStatus;
import com.example.homework.repository.ClazzRepository;
import com.example.homework.repository.UserRepository;
import com.example.homework.security.TokenService;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ClazzRepository clazzRepository;

    public UserService(UserRepository userRepository, ClazzRepository clazzRepository) {
        this.userRepository = userRepository;
        this.clazzRepository = clazzRepository;
    }

    public Map<String, Object> toProfile(User user) {
        Clazz clazz = user.getClazz();
        Map<String, Object> map = DtoSupport.map(
                "id", user.getId(),
                "username", user.getUsername(),
                "name", user.getName(),
                "role", user.getRole().name(),
                "roleLabel", user.getRole().label(),
                "studentNo", user.getStudentNo(),
                "email", user.getEmail(),
                "phone", user.getPhone(),
                "title", user.getTitle(),
                "status", user.getStatus().name(),
                "statusLabel", user.getStatus().label(),
                "avatar", user.getName() == null || user.getName().isEmpty() ? "?" : user.getName().substring(0, 1),
                "createdAt", DtoSupport.fmt(user.getCreatedAt())
        );
        if (clazz != null) {
            map.put("clazzId", clazz.getId());
            map.put("clazzName", clazz.getName());
            map.put("grade", clazz.getGrade());
            if (clazz.getMajor() != null) {
                map.put("majorId", clazz.getMajor().getId());
                map.put("majorName", clazz.getMajor().getName());
                map.put("college", clazz.getMajor().getCollege());
            }
        }
        return map;
    }

    /**
     * 在事务内按 id 重新加载后再映射。
     * AuthInterceptor 是在事务外把实体放进 UserContext 的，直接读它的延迟关联
     * 会抛 LazyInitializationException（学生个人中心 500 的根因）。
     */
    @Transactional(readOnly = true)
    public Map<String, Object> profile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(401, "账号不存在"));
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> toBrief(User user) {
        return DtoSupport.map(
                "id", user.getId(),
                "name", user.getName(),
                "username", user.getUsername(),
                "studentNo", user.getStudentNo(),
                "avatar", user.getName() == null || user.getName().isEmpty() ? "?" : user.getName().substring(0, 1),
                "clazzName", user.getClazz() == null ? null : user.getClazz().getName(),
                "majorName", user.getClazz() == null || user.getClazz().getMajor() == null
                        ? null : user.getClazz().getMajor().getName()
        );
    }

    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> list(String role, String keyword, Long clazzId,
                                                String status, int page, int size) {
        List<User> users = userRepository.findAll().stream()
                .filter(u -> role == null || role.isBlank() || u.getRole().name().equalsIgnoreCase(role))
                .filter(u -> status == null || status.isBlank() || u.getStatus().name().equalsIgnoreCase(status))
                .filter(u -> clazzId == null || (u.getClazz() != null && clazzId.equals(u.getClazz().getId())))
                .filter(u -> keyword == null || keyword.isBlank()
                        || u.getName().contains(keyword)
                        || u.getUsername().contains(keyword)
                        || (u.getStudentNo() != null && u.getStudentNo().contains(keyword)))
                .sorted(Comparator.comparing(User::getRole).thenComparing(User::getUsername))
                .toList();

        int from = Math.min((page - 1) * size, users.size());
        int to = Math.min(from + size, users.size());
        List<Map<String, Object>> list = users.subList(from, to).stream().map(this::toProfile).toList();
        return PageResult.of(list, users.size(), page, size);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> teachers() {
        return userRepository.findByRole(Role.TEACHER).stream()
                .map(u -> DtoSupport.map("id", u.getId(), "name", u.getName(), "title", u.getTitle()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> studentsOfClazz(Long clazzId) {
        return userRepository.findByClazzIdAndRole(clazzId, Role.STUDENT).stream()
                .sorted(Comparator.comparing(User::getStudentNo))
                .map(u -> DtoSupport.map(
                        "id", u.getId(),
                        "name", u.getName(),
                        "studentNo", u.getStudentNo(),
                        "username", u.getUsername(),
                        "clazzName", u.getClazz() == null ? null : u.getClazz().getName()))
                .toList();
    }

    public record UserForm(String username, String name, String role, String studentNo,
                           String email, String phone, String title, Long clazzId, String password) {
    }

    @Transactional
    public Map<String, Object> create(UserForm form) {
        if (form.username() == null || form.username().isBlank() || form.name() == null || form.name().isBlank()) {
            throw new BusinessException("账号与姓名不能为空");
        }
        if (userRepository.existsByUsername(form.username().trim())) {
            throw new BusinessException("账号已存在：" + form.username());
        }
        User user = new User();
        user.setUsername(form.username().trim());
        user.setName(form.name().trim());
        user.setRole(parseRole(form.role()));
        user.setPassword(TokenService.hashPassword(
                form.password() == null || form.password().isBlank() ? "123456" : form.password()));
        user.setStudentNo(form.studentNo());
        user.setEmail(form.email());
        user.setPhone(form.phone());
        user.setTitle(form.title());
        user.setStatus(UserStatus.ACTIVE);
        if (form.clazzId() != null) {
            user.setClazz(clazzRepository.findById(form.clazzId())
                    .orElseThrow(() -> new BusinessException("班级不存在")));
        }
        return toProfile(userRepository.save(user));
    }

    @Transactional
    public Map<String, Object> update(Long id, UserForm form) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        // 部分更新：只有显式提交的字段才覆盖，避免把未提交的邮箱/电话/班级清空
        if (form.name() != null && !form.name().isBlank()) {
            user.setName(form.name().trim());
        }
        if (form.studentNo() != null) {
            user.setStudentNo(form.studentNo().isBlank() ? null : form.studentNo().trim());
        }
        if (form.email() != null) {
            user.setEmail(form.email().isBlank() ? null : form.email().trim());
        }
        if (form.phone() != null) {
            user.setPhone(form.phone().isBlank() ? null : form.phone().trim());
        }
        if (form.title() != null) {
            user.setTitle(form.title().isBlank() ? null : form.title().trim());
        }
        if (form.role() != null && !form.role().isBlank()) {
            user.setRole(parseRole(form.role()));
        }
        if (form.clazzId() != null) {
            user.setClazz(clazzRepository.findById(form.clazzId())
                    .orElseThrow(() -> new BusinessException("班级不存在")));
        }
        return toProfile(userRepository.save(user));
    }

    @Transactional
    public void updateStatus(Long id, String status) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        if (user.getId().equals(UserContext.currentUserId())) {
            throw new BusinessException("不能停用当前登录账号");
        }
        UserStatus target;
        try {
            target = UserStatus.valueOf(String.valueOf(status).trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("账号状态不合法：" + status);
        }
        user.setStatus(target);
        userRepository.save(user);
    }

    private Role parseRole(String raw) {
        try {
            return Role.valueOf(String.valueOf(raw).trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("角色不合法：" + raw);
        }
    }

    @Transactional
    public void resetPassword(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        user.setPassword(TokenService.hashPassword("123456"));
        userRepository.save(user);
    }

    @Transactional
    public void changePassword(String oldPassword, String newPassword) {
        User user = UserContext.currentUser();
        User fresh = userRepository.findById(user.getId()).orElseThrow(() -> new BusinessException("用户不存在"));
        if (!TokenService.hashPassword(oldPassword).equals(fresh.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("新密码长度不得少于 6 位");
        }
        fresh.setPassword(TokenService.hashPassword(newPassword));
        userRepository.save(fresh);
    }

    @Transactional(readOnly = true)
    public User getRequired(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
    }
}
