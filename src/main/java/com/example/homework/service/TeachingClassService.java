package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.*;
import com.example.homework.domain.enums.EnrollmentStatus;
import com.example.homework.domain.enums.Role;
import com.example.homework.repository.*;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class TeachingClassService {

    private final TeachingClassRepository teachingClassRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final ClazzRepository clazzRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;

    public TeachingClassService(TeachingClassRepository teachingClassRepository, CourseRepository courseRepository,
                                UserRepository userRepository, ClazzRepository clazzRepository,
                                EnrollmentRepository enrollmentRepository, AssignmentRepository assignmentRepository,
                                SubmissionRepository submissionRepository) {
        this.teachingClassRepository = teachingClassRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.clazzRepository = clazzRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
    }

    /** 当前用户可见的教学班：管理员全部、教师本人、学生已选 */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> visible(String keyword, String semester) {
        User current = UserContext.currentUser();
        List<TeachingClass> classes;
        if (current.getRole() == Role.ADMIN) {
            classes = teachingClassRepository.findAll();
        } else if (current.getRole() == Role.TEACHER) {
            classes = teachingClassRepository.findByTeacherId(current.getId());
        } else {
            classes = enrollmentRepository.findByStudentIdAndStatus(current.getId(), EnrollmentStatus.ENROLLED)
                    .stream().map(Enrollment::getTeachingClass).toList();
        }
        return classes.stream()
                .filter(tc -> semester == null || semester.isBlank() || semester.equals(tc.getSemester()))
                .filter(tc -> keyword == null || keyword.isBlank()
                        || tc.getCourse().getName().contains(keyword) || tc.getName().contains(keyword)
                        || tc.getTeacher().getName().contains(keyword))
                .sorted(Comparator.comparing(TeachingClass::getId))
                .map(this::toMap)
                .toList();
    }

    public Map<String, Object> toMap(TeachingClass tc) {
        long studentCount = enrollmentRepository.countByTeachingClassIdAndStatus(tc.getId(), EnrollmentStatus.ENROLLED);
        int assignmentCount = assignmentRepository.findByTeachingClassIdOrderByDeadlineDesc(tc.getId()).size();
        return DtoSupport.map(
                "id", tc.getId(),
                "name", tc.getName(),
                "semester", tc.getSemester(),
                "schedule", tc.getSchedule(),
                "classroom", tc.getClassroom(),
                "finished", tc.getFinished(),
                "courseId", tc.getCourse().getId(),
                "courseName", tc.getCourse().getName(),
                "courseCode", tc.getCourse().getCode(),
                "credit", tc.getCourse().getCredit(),
                "color", tc.getCourse().getColor(),
                "teacherId", tc.getTeacher().getId(),
                "teacherName", tc.getTeacher().getName(),
                "teacherTitle", tc.getTeacher().getTitle(),
                "clazzId", tc.getClazz() == null ? null : tc.getClazz().getId(),
                "clazzName", tc.getClazz() == null ? null : tc.getClazz().getName(),
                "majorName", tc.getClazz() == null || tc.getClazz().getMajor() == null
                        ? null : tc.getClazz().getMajor().getName(),
                "studentCount", studentCount,
                "assignmentCount", assignmentCount);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        TeachingClass tc = getRequired(id);
        checkVisible(tc, UserContext.currentUser());
        Map<String, Object> map = toMap(tc);
        List<Map<String, Object>> students = enrollmentRepository
                .findByTeachingClassIdAndStatus(id, EnrollmentStatus.ENROLLED).stream()
                .map(Enrollment::getStudent)
                .sorted(Comparator.comparing(User::getStudentNo, Comparator.nullsLast(String::compareTo)))
                .map(s -> DtoSupport.map(
                        "id", s.getId(),
                        "name", s.getName(),
                        "studentNo", s.getStudentNo(),
                        "clazzName", s.getClazz() == null ? null : s.getClazz().getName()))
                .toList();
        map.put("students", students);
        map.put("assignments", assignmentRepository.findByTeachingClassIdOrderByDeadlineDesc(id).stream()
                .map(a -> DtoSupport.map(
                        "id", a.getId(),
                        "title", a.getTitle(),
                        "type", a.getType().name(),
                        "typeLabel", a.getType().label(),
                        "status", a.getStatus().name(),
                        "statusLabel", a.getStatus().label(),
                        "deadline", DtoSupport.fmt(a.getDeadline()),
                        "totalScore", a.getTotalScore(),
                        "submittedCount", submissionRepository.countByAssignmentId(a.getId()),
                        "gradedCount", submissionRepository.countByAssignmentIdAndStatus(
                                a.getId(), com.example.homework.domain.enums.SubmissionStatus.GRADED)))
                .toList());
        return map;
    }

    @Transactional
    public Map<String, Object> save(Long id, Map<String, Object> body) {
        TeachingClass tc = id == null ? new TeachingClass()
                : teachingClassRepository.findById(id).orElseThrow(() -> new BusinessException("教学班不存在"));
        User current = UserContext.currentUser();
        Object courseId = body.get("courseId");
        Object teacherId = body.get("teacherId");
        if (id != null && current.getRole() == Role.TEACHER
                && !tc.getTeacher().getId().equals(current.getId())) {
            throw new BusinessException(403, "只能修改本人任教的教学班");
        }
        if (current.getRole() == Role.TEACHER) {
            // 教师只能把教学班挂在自己名下，避免通过 teacherId 抢占他人教学班
            teacherId = current.getId();
        }
        if (courseId == null || teacherId == null) {
            throw new BusinessException("请选择课程与授课教师");
        }
        Course course = courseRepository.findById(Long.valueOf(String.valueOf(courseId)))
                .orElseThrow(() -> new BusinessException("课程不存在"));
        User teacher = userRepository.findById(Long.valueOf(String.valueOf(teacherId)))
                .orElseThrow(() -> new BusinessException("教师不存在"));
        tc.setCourse(course);
        tc.setTeacher(teacher);
        Object clazzId = body.get("clazzId");
        tc.setClazz(clazzId == null ? null : clazzRepository.findById(Long.valueOf(String.valueOf(clazzId))).orElse(null));
        String name = (String) body.get("name");
        tc.setName(name == null || name.isBlank()
                ? course.getName() + "-" + (tc.getClazz() == null ? "" : tc.getClazz().getName())
                : name.trim());
        tc.setSemester((String) body.getOrDefault("semester", course.getSemester()));
        tc.setSchedule((String) body.get("schedule"));
        tc.setClassroom((String) body.get("classroom"));
        if (body.containsKey("finished")) {
            Object finished = body.get("finished");
            tc.setFinished(finished != null && Boolean.parseBoolean(String.valueOf(finished)));
        } else if (tc.getFinished() == null) {
            tc.setFinished(false);
        }
        teachingClassRepository.save(tc);

        // 若指定了行政班，则自动把该班学生加入选课名单
        if (tc.getClazz() != null) {
            for (User student : userRepository.findByClazzIdAndRole(tc.getClazz().getId(), Role.STUDENT)) {
                Enrollment enrollment = enrollmentRepository
                        .findByTeachingClassIdAndStudentId(tc.getId(), student.getId()).orElse(null);
                if (enrollment == null) {
                    Enrollment e = new Enrollment();
                    e.setTeachingClass(tc);
                    e.setStudent(student);
                    e.setStatus(EnrollmentStatus.ENROLLED);
                    e.setCreatedAt(LocalDateTime.now());
                    enrollmentRepository.save(e);
                } else if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
                    enrollment.setStatus(EnrollmentStatus.ENROLLED);
                    enrollmentRepository.save(enrollment);
                }
            }
        }
        return toMap(tc);
    }

    @Transactional
    public void delete(Long id) {
        if (!assignmentRepository.findByTeachingClassIdOrderByDeadlineDesc(id).isEmpty()) {
            throw new BusinessException("该教学班下已有作业，无法删除");
        }
        // 已退选(DROPPED)的记录同样是外键引用，必须一起清理，否则删除会触发约束冲突
        enrollmentRepository.deleteAll(enrollmentRepository.findByTeachingClassId(id));
        teachingClassRepository.deleteById(id);
    }

    /** 学生自主选课 */
    @Transactional
    public void enroll(Long teachingClassId) {
        User student = UserContext.currentUser();
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException("仅学生可选课");
        }
        TeachingClass tc = getRequired(teachingClassId);
        Enrollment enrollment = enrollmentRepository
                .findByTeachingClassIdAndStudentId(teachingClassId, student.getId())
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setTeachingClass(tc);
                    e.setStudent(student);
                    return e;
                });
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollment.setCreatedAt(LocalDateTime.now());
        enrollmentRepository.save(enrollment);
    }

    @Transactional
    public void drop(Long teachingClassId) {
        User student = UserContext.currentUser();
        Enrollment enrollment = enrollmentRepository
                .findByTeachingClassIdAndStudentId(teachingClassId, student.getId())
                .orElseThrow(() -> new BusinessException("尚未选修该课程"));
        enrollment.setStatus(EnrollmentStatus.DROPPED);
        enrollmentRepository.save(enrollment);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> optionalCourses() {
        User student = UserContext.currentUser();
        List<Long> enrolled = enrollmentRepository
                .findByStudentIdAndStatus(student.getId(), EnrollmentStatus.ENROLLED)
                .stream().map(e -> e.getTeachingClass().getId()).toList();
        List<Map<String, Object>> result = new ArrayList<>();
        for (TeachingClass tc : teachingClassRepository.findAll()) {
            if (!enrolled.contains(tc.getId())) {
                Map<String, Object> map = toMap(tc);
                map.put("enrolled", false);
                result.add(map);
            }
        }
        return result;
    }

    /** 教学班详情包含完整名单，需按角色收敛可见范围 */
    private void checkVisible(TeachingClass tc, User current) {
        if (current.getRole() == Role.ADMIN) {
            return;
        }
        if (current.getRole() == Role.TEACHER) {
            if (!tc.getTeacher().getId().equals(current.getId())) {
                throw new BusinessException(403, "无权查看他人任教的教学班");
            }
            return;
        }
        boolean enrolled = enrollmentRepository
                .findByTeachingClassIdAndStudentId(tc.getId(), current.getId())
                .map(e -> e.getStatus() == EnrollmentStatus.ENROLLED).orElse(false);
        if (!enrolled) {
            throw new BusinessException(403, "未选修该课程，无法查看教学班信息");
        }
    }

    @Transactional(readOnly = true)
    public TeachingClass getRequired(Long id) {
        return teachingClassRepository.findById(id).orElseThrow(() -> new BusinessException("教学班不存在"));
    }
}
