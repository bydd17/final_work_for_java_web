package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.Course;
import com.example.homework.domain.Major;
import com.example.homework.repository.CourseRepository;
import com.example.homework.repository.MajorRepository;
import com.example.homework.repository.TeachingClassRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class CourseService {

    private static final String[] COLORS = {"#4f7cf5", "#12b886", "#f59f00", "#e8590c", "#7048e8", "#0c8599"};

    private final CourseRepository courseRepository;
    private final MajorRepository majorRepository;
    private final TeachingClassRepository teachingClassRepository;

    public CourseService(CourseRepository courseRepository, MajorRepository majorRepository,
                         TeachingClassRepository teachingClassRepository) {
        this.courseRepository = courseRepository;
        this.majorRepository = majorRepository;
        this.teachingClassRepository = teachingClassRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String keyword, Long majorId) {
        return courseRepository.findAll().stream()
                .filter(c -> majorId == null || (c.getMajor() != null && majorId.equals(c.getMajor().getId())))
                .filter(c -> keyword == null || keyword.isBlank()
                        || c.getName().contains(keyword) || c.getCode().contains(keyword))
                .sorted(Comparator.comparing(Course::getCode))
                .map(this::toMap)
                .toList();
    }

    private Map<String, Object> toMap(Course c) {
        return DtoSupport.map(
                "id", c.getId(),
                "code", c.getCode(),
                "name", c.getName(),
                "credit", c.getCredit(),
                "semester", c.getSemester(),
                "description", c.getDescription(),
                "color", c.getColor(),
                "majorId", c.getMajor() == null ? null : c.getMajor().getId(),
                "majorName", c.getMajor() == null ? null : c.getMajor().getName(),
                "teachingClassCount", teachingClassRepository.countByCourseId(c.getId()));
    }

    @Transactional
    public Map<String, Object> save(Long id, Map<String, Object> body) {
        String code = (String) body.get("code");
        String name = (String) body.get("name");
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new BusinessException("课程代码与名称不能为空");
        }
        courseRepository.findByCode(code.trim()).ifPresent(existing -> {
            if (id == null || !existing.getId().equals(id)) {
                throw new BusinessException("课程代码已存在：" + code.trim());
            }
        });
        Course course = id == null ? new Course()
                : courseRepository.findById(id).orElseThrow(() -> new BusinessException("课程不存在"));
        course.setCode(code.trim());
        course.setName(name.trim());
        Object credit = body.get("credit");
        course.setCredit(credit == null ? 3.0 : Double.valueOf(String.valueOf(credit)));
        course.setSemester((String) body.get("semester"));
        course.setDescription((String) body.get("description"));
        Object majorId = body.get("majorId");
        if (majorId != null) {
            Major major = majorRepository.findById(Long.valueOf(String.valueOf(majorId))).orElse(null);
            course.setMajor(major);
        }
        String color = (String) body.get("color");
        course.setColor(color == null || color.isBlank()
                ? COLORS[Math.floorMod(name.hashCode(), COLORS.length)] : color);
        courseRepository.save(course);
        return toMap(course);
    }

    @Transactional
    public void delete(Long id) {
        if (teachingClassRepository.countByCourseId(id) > 0) {
            throw new BusinessException("该课程已开设教学班，无法删除");
        }
        courseRepository.deleteById(id);
    }
}
