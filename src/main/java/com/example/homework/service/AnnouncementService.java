package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.Announcement;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.Role;
import com.example.homework.repository.AnnouncementRepository;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository) {
        this.announcementRepository = announcementRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(boolean all) {
        User current = UserContext.currentUser();
        // all 参数只对管理员有效，否则学生能读到发给其他角色的公告
        boolean includeAll = all && current.getRole() == Role.ADMIN;
        return announcementRepository.findAllByOrderByPinnedDescCreatedAtDesc().stream()
                .filter(a -> includeAll || a.getTargetRole() == null || a.getTargetRole() == current.getRole())
                .map(a -> DtoSupport.map(
                        "id", a.getId(),
                        "title", a.getTitle(),
                        "content", a.getContent(),
                        "targetRole", a.getTargetRole() == null ? "ALL" : a.getTargetRole().name(),
                        "targetLabel", a.getTargetRole() == null ? "全站" : a.getTargetRole().label(),
                        "pinned", a.getPinned(),
                        "publisherName", a.getPublisher() == null ? "系统" : a.getPublisher().getName(),
                        "publisherId", a.getPublisher() == null ? null : a.getPublisher().getId(),
                        // 前端按此标记决定是否显示“编辑/删除”，与下方 save/delete 的鉴权规则保持一致
                        "canEdit", canModify(a, current),
                        "createdAt", DtoSupport.fmt(a.getCreatedAt())))
                .toList();
    }

    @Transactional
    public Map<String, Object> save(Long id, Map<String, Object> body) {
        User current = UserContext.currentUser();
        String title = (String) body.get("title");
        String content = (String) body.get("content");
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw new BusinessException("标题与内容不能为空");
        }
        Announcement announcement = id == null ? new Announcement()
                : announcementRepository.findById(id).orElseThrow(() -> new BusinessException("公告不存在"));
        if (id != null && !canModify(announcement, current)) {
            throw new BusinessException(403, "只能修改本人发布的公告");
        }
        announcement.setTitle(title.trim());
        announcement.setContent(content);
        String targetRole = (String) body.get("targetRole");
        announcement.setTargetRole(targetRole == null || targetRole.isBlank() || "ALL".equals(targetRole)
                ? null : Role.valueOf(targetRole));
        Object pinned = body.get("pinned");
        announcement.setPinned(pinned != null && Boolean.parseBoolean(String.valueOf(pinned)));
        if (id == null) {
            announcement.setPublisher(current);
            announcement.setCreatedAt(LocalDateTime.now());
        }
        announcementRepository.save(announcement);
        return DtoSupport.map("id", announcement.getId());
    }

    @Transactional
    public void delete(Long id) {
        User current = UserContext.currentUser();
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new BusinessException("公告不存在"));
        if (!canModify(announcement, current)) {
            throw new BusinessException(403, "只能删除本人发布的公告");
        }
        announcementRepository.delete(announcement);
    }

    /** 管理员可管理全部公告；教师只能修改、删除本人发布的公告。 */
    private boolean canModify(Announcement announcement, User current) {
        if (current.getRole() == Role.ADMIN) {
            return true;
        }
        return current.getRole() == Role.TEACHER
                && announcement.getPublisher() != null
                && announcement.getPublisher().getId().equals(current.getId());
    }
}
