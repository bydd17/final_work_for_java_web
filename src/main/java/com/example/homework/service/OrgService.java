package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.Clazz;
import com.example.homework.domain.Major;
import com.example.homework.domain.enums.Role;
import com.example.homework.repository.ClazzRepository;
import com.example.homework.repository.CourseRepository;
import com.example.homework.repository.MajorRepository;
import com.example.homework.repository.TeachingClassRepository;
import com.example.homework.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 专业与班级的组织结构管理 */
@Service
public class OrgService {

    private final MajorRepository majorRepository;
    private final ClazzRepository clazzRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final TeachingClassRepository teachingClassRepository;

    public OrgService(MajorRepository majorRepository, ClazzRepository clazzRepository,
                      UserRepository userRepository, CourseRepository courseRepository,
                      TeachingClassRepository teachingClassRepository) {
        this.majorRepository = majorRepository;
        this.clazzRepository = clazzRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.teachingClassRepository = teachingClassRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> majors() {
        return majorRepository.findAll().stream()
                .sorted(Comparator.comparing(Major::getCode))
                .map(m -> DtoSupport.map(
                        "id", m.getId(),
                        "code", m.getCode(),
                        "name", m.getName(),
                        "college", m.getCollege(),
                        "description", m.getDescription(),
                        "classCount", clazzRepository.countByMajorId(m.getId()),
                        "courseCount", courseRepository.findByMajorId(m.getId()).size()))
                .toList();
    }

    @Transactional
    public Map<String, Object> saveMajor(Long id, Map<String, Object> body) {
        String code = (String) body.get("code");
        String name = (String) body.get("name");
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new BusinessException("专业代码与名称不能为空");
        }
        majorRepository.findByCode(code.trim()).ifPresent(existing -> {
            if (id == null || !existing.getId().equals(id)) {
                throw new BusinessException("专业代码已存在：" + code.trim());
            }
        });
        Major major = id == null ? new Major()
                : majorRepository.findById(id).orElseThrow(() -> new BusinessException("专业不存在"));
        major.setCode(code.trim());
        major.setName(name.trim());
        major.setCollege((String) body.get("college"));
        major.setDescription((String) body.get("description"));
        majorRepository.save(major);
        return DtoSupport.map("id", major.getId());
    }

    @Transactional
    public void deleteMajor(Long id) {
        if (!clazzRepository.findByMajorIdOrderByGradeDesc(id).isEmpty()) {
            throw new BusinessException("该专业下仍有班级，无法删除");
        }
        if (!courseRepository.findByMajorId(id).isEmpty()) {
            throw new BusinessException("该专业下仍有课程，无法删除");
        }
        majorRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> clazzes(Long majorId) {
        List<Clazz> clazzes = majorId == null
                ? clazzRepository.findAll()
                : clazzRepository.findByMajorIdOrderByGradeDesc(majorId);
        return clazzes.stream()
                .sorted(Comparator.comparing(Clazz::getGrade,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Clazz::getName))
                .map(c -> DtoSupport.map(
                        "id", c.getId(),
                        "name", c.getName(),
                        "grade", c.getGrade(),
                        "advisor", c.getAdvisor(),
                        "majorId", c.getMajor() == null ? null : c.getMajor().getId(),
                        "majorName", c.getMajor() == null ? null : c.getMajor().getName(),
                        "college", c.getMajor() == null ? null : c.getMajor().getCollege(),
                        "studentCount", userRepository.countByClazzIdAndRole(c.getId(), Role.STUDENT),
                        "teachingClassCount", teachingClassRepository.findByClazzId(c.getId()).size()))
                .toList();
    }

    @Transactional
    public Map<String, Object> saveClazz(Long id, Map<String, Object> body) {
        String name = (String) body.get("name");
        if (name == null || name.isBlank()) {
            throw new BusinessException("班级名称不能为空");
        }
        Clazz clazz = id == null ? new Clazz()
                : clazzRepository.findById(id).orElseThrow(() -> new BusinessException("班级不存在"));
        clazz.setName(name.trim());
        Object grade = body.get("grade");
        clazz.setGrade(grade == null ? null : Integer.valueOf(String.valueOf(grade)));
        clazz.setAdvisor((String) body.get("advisor"));
        Object majorId = body.get("majorId");
        if (majorId != null) {
            clazz.setMajor(majorRepository.findById(Long.valueOf(String.valueOf(majorId)))
                    .orElseThrow(() -> new BusinessException("专业不存在")));
        }
        clazzRepository.save(clazz);
        return DtoSupport.map("id", clazz.getId());
    }

    @Transactional
    public void deleteClazz(Long id) {
        if (userRepository.countByClazzIdAndRole(id, Role.STUDENT) > 0) {
            throw new BusinessException("该班级仍有学生，无法删除");
        }
        if (!teachingClassRepository.findByClazzId(id).isEmpty()) {
            throw new BusinessException("该班级已被教学班引用，无法删除");
        }
        clazzRepository.deleteById(id);
    }
}
