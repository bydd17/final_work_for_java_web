package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.*;
import com.example.homework.domain.enums.*;
import com.example.homework.repository.*;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;
    private final DiscussionRepository discussionRepository;
    private final NotificationService notificationService;

    public AssignmentService(AssignmentRepository assignmentRepository,
                             TeachingClassRepository teachingClassRepository,
                             EnrollmentRepository enrollmentRepository,
                             SubmissionRepository submissionRepository,
                             DiscussionRepository discussionRepository,
                             NotificationService notificationService) {
        this.assignmentRepository = assignmentRepository;
        this.teachingClassRepository = teachingClassRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.submissionRepository = submissionRepository;
        this.discussionRepository = discussionRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long teachingClassId, String keyword, String status, String type) {
        User current = UserContext.currentUser();
        List<TeachingClass> classes = visibleClasses(current);
        List<Long> classIds = classes.stream().map(TeachingClass::getId).toList();

        List<Assignment> assignments = classIds.isEmpty()
                ? List.of()
                : assignmentRepository.findByTeachingClassIdInOrderByDeadlineDesc(classIds);

        return assignments.stream()
                .filter(a -> current.getRole() != Role.STUDENT || a.getStatus() != AssignmentStatus.DRAFT)
                .filter(a -> teachingClassId == null || teachingClassId.equals(a.getTeachingClass().getId()))
                .filter(a -> status == null || status.isBlank() || a.getStatus().name().equalsIgnoreCase(status))
                .filter(a -> type == null || type.isBlank() || a.getType().name().equalsIgnoreCase(type))
                .filter(a -> keyword == null || keyword.isBlank() || a.getTitle().contains(keyword))
                // 截止时间倒序；reversed() 会把 nullsLast 一起翻成 nullsFirst，必须显式指定
                .sorted(Comparator.comparing(Assignment::getDeadline,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(a -> toMap(a, current))
                .toList();
    }

    private List<TeachingClass> visibleClasses(User current) {
        if (current.getRole() == Role.ADMIN) {
            return teachingClassRepository.findAll();
        }
        if (current.getRole() == Role.TEACHER) {
            return teachingClassRepository.findByTeacherId(current.getId());
        }
        return enrollmentRepository.findByStudentIdAndStatus(current.getId(), EnrollmentStatus.ENROLLED)
                .stream().map(Enrollment::getTeachingClass).toList();
    }

    public Map<String, Object> toMap(Assignment a, User viewer) {
        long totalStudents = enrollmentRepository.countByTeachingClassIdAndStatus(
                a.getTeachingClass().getId(), EnrollmentStatus.ENROLLED);
        long submitted = submissionRepository.countByAssignmentId(a.getId());
        long graded = submissionRepository.countByAssignmentIdAndStatus(a.getId(), SubmissionStatus.GRADED);
        boolean expired = a.getDeadline() != null && a.getDeadline().isBefore(LocalDateTime.now());

        Map<String, Object> map = DtoSupport.map(
                "id", a.getId(),
                "title", a.getTitle(),
                "description", a.getDescription(),
                "requirement", a.getRequirement(),
                "type", a.getType().name(),
                "typeLabel", a.getType().label(),
                "totalScore", a.getTotalScore(),
                "allowLate", a.getAllowLate(),
                "publishTime", DtoSupport.fmt(a.getPublishTime()),
                "deadline", DtoSupport.fmt(a.getDeadline()),
                "status", a.getStatus().name(),
                "statusLabel", a.getStatus().label(),
                "expired", expired,
                "createdAt", DtoSupport.fmt(a.getCreatedAt()),
                "teachingClassId", a.getTeachingClass().getId(),
                "teachingClassName", a.getTeachingClass().getName(),
                "courseName", a.getTeachingClass().getCourse().getName(),
                "courseCode", a.getTeachingClass().getCourse().getCode(),
                "courseColor", a.getTeachingClass().getCourse().getColor(),
                "className", a.getTeachingClass().getClazz() == null ? null : a.getTeachingClass().getClazz().getName(),
                "teacherName", a.getTeachingClass().getTeacher().getName(),
                "studentCount", totalStudents,
                "submittedCount", submitted,
                "gradedCount", graded,
                "ungradedCount", submitted - graded,
                "submitRate", totalStudents == 0 ? 0 : Math.round(submitted * 1000.0 / totalStudents) / 10.0,
                "discussionCount", discussionRepository.countByAssignmentId(a.getId()),
                "remainingHours", a.getDeadline() == null ? null : Duration.between(LocalDateTime.now(), a.getDeadline()).toHours()
        );

        if (viewer.getRole() == Role.STUDENT) {
            Submission sub = submissionRepository.findByAssignmentIdAndStudentId(a.getId(), viewer.getId()).orElse(null);
            map.put("myStatus", sub == null ? "NOT_SUBMITTED" : sub.getStatus().name());
            map.put("myStatusLabel", sub == null ? "未提交" : sub.getStatus().label());
            map.put("myScore", sub == null ? null : sub.getScore());
            map.put("mySubmitTime", sub == null ? null : DtoSupport.fmt(sub.getSubmitTime()));
            map.put("myLate", sub == null ? null : sub.getLate());
            map.put("submissionId", sub == null ? null : sub.getId());
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        User current = UserContext.currentUser();
        Assignment assignment = getRequired(id);
        checkVisible(assignment, current);
        Map<String, Object> map = toMap(assignment, current);

        List<Submission> submissions = submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(id);
        double avg = submissions.stream().filter(s -> s.getScore() != null)
                .mapToDouble(Submission::getScore).average().orElse(0);
        double max = submissions.stream().filter(s -> s.getScore() != null)
                .mapToDouble(Submission::getScore).max().orElse(0);
        map.put("averageScore", Math.round(avg * 10) / 10.0);
        map.put("maxScore", max);
        if (current.getRole() == Role.STUDENT) {
            Submission sub = submissionRepository.findByAssignmentIdAndStudentId(id, current.getId()).orElse(null);
            map.put("mySubmission", sub == null ? null : Map.of(
                    "id", sub.getId(),
                    "content", sub.getContent() == null ? "" : sub.getContent(),
                    "codeLanguage", sub.getCodeLanguage() == null ? "" : sub.getCodeLanguage(),
                    "fileName", sub.getFileName() == null ? "" : sub.getFileName(),
                    "submitTime", sub.getSubmitTime() == null ? "" : DtoSupport.fmt(sub.getSubmitTime()),
                    "status", sub.getStatus().name(),
                    "score", sub.getScore() == null ? -1 : sub.getScore(),
                    "comment", sub.getComment() == null ? "" : sub.getComment(),
                    "submitCount", sub.getSubmitCount() == null ? 1 : sub.getSubmitCount(),
                    "late", Boolean.TRUE.equals(sub.getLate())));
        }
        return map;
    }

    private void checkVisible(Assignment assignment, User current) {
        if (current.getRole() == Role.ADMIN) {
            return;
        }
        if (current.getRole() == Role.TEACHER) {
            if (!assignment.getTeachingClass().getTeacher().getId().equals(current.getId())) {
                throw new BusinessException(403, "无权查看其他教师的作业");
            }
            return;
        }
        boolean enrolled = enrollmentRepository
                .findByTeachingClassIdAndStudentId(assignment.getTeachingClass().getId(), current.getId())
                .map(e -> e.getStatus() == EnrollmentStatus.ENROLLED).orElse(false);
        if (!enrolled || assignment.getStatus() == AssignmentStatus.DRAFT) {
            throw new BusinessException(403, "无权查看该作业");
        }
    }

    @Transactional
    public Map<String, Object> save(Long id, Map<String, Object> body) {
        User current = UserContext.currentUser();
        Assignment assignment;
        if (id == null) {
            assignment = new Assignment();
            Object tcId = body.get("teachingClassId");
            if (tcId == null) {
                throw new BusinessException("请选择所属教学班");
            }
            TeachingClass tc = teachingClassRepository.findById(Long.valueOf(String.valueOf(tcId)))
                    .orElseThrow(() -> new BusinessException("教学班不存在"));
            if (current.getRole() == Role.TEACHER
                    && !tc.getTeacher().getId().equals(current.getId())) {
                throw new BusinessException(403, "只能为本人任教的教学班布置作业");
            }
            assignment.setTeachingClass(tc);
            assignment.setTeacher(tc.getTeacher());
            assignment.setStatus(AssignmentStatus.DRAFT);
        } else {
            assignment = getRequired(id);
            if (current.getRole() == Role.TEACHER
                    && !assignment.getTeachingClass().getTeacher().getId().equals(current.getId())) {
                throw new BusinessException(403, "无权修改该作业");
            }
        }

        String title = (String) body.get("title");
        if (title == null || title.isBlank()) {
            throw new BusinessException("作业标题不能为空");
        }
        assignment.setTitle(title.trim());
        assignment.setDescription((String) body.get("description"));
        assignment.setRequirement((String) body.get("requirement"));
        String type = (String) body.get("type");
        if (type != null && !type.isBlank()) {
            try {
                assignment.setType(AssignmentType.valueOf(type.trim()));
            } catch (IllegalArgumentException e) {
                throw new BusinessException("未知的作业类型：" + type);
            }
        }
        Object totalScore = body.get("totalScore");
        double parsedTotal = 100.0;
        if (totalScore != null) {
            try {
                parsedTotal = Double.parseDouble(String.valueOf(totalScore));
            } catch (NumberFormatException e) {
                throw new BusinessException("作业满分应为数字：" + totalScore);
            }
        }
        // 满分为 0 会让百分比计算出现 0/0，必须拦在入口
        if (!(parsedTotal > 0)) {
            throw new BusinessException("作业满分必须大于 0");
        }
        assignment.setTotalScore(parsedTotal);
        Object allowLate = body.get("allowLate");
        assignment.setAllowLate(allowLate == null || Boolean.parseBoolean(String.valueOf(allowLate)));
        Object deadline = body.get("deadline");
        if (deadline == null || String.valueOf(deadline).isBlank()) {
            throw new BusinessException("请设置截止时间");
        }
        assignment.setDeadline(parseDateTime(String.valueOf(deadline)));
        if (assignment.getPublishTime() == null) {
            assignment.setPublishTime(LocalDateTime.now());
        }
        assignmentRepository.save(assignment);
        return toMap(assignment, current);
    }

    private LocalDateTime parseDateTime(String raw) {
        String value = raw.replace('T', ' ').trim();
        try {
            if (value.length() == 16) {
                value = value + ":00";
            }
            return LocalDateTime.parse(value.replace(' ', 'T'));
        } catch (Exception e) {
            throw new BusinessException("时间格式不正确，应为 yyyy-MM-dd HH:mm");
        }
    }

    @Transactional
    public void publish(Long id) {
        Assignment assignment = getRequired(id);
        checkOwner(assignment, UserContext.currentUser());
        if (assignment.getStatus() == AssignmentStatus.PUBLISHED) {
            throw new BusinessException("作业已处于发布状态");
        }
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        assignment.setPublishTime(LocalDateTime.now());
        assignmentRepository.save(assignment);
        List<Long> studentIds = enrollmentRepository
                .findByTeachingClassIdAndStatus(assignment.getTeachingClass().getId(), EnrollmentStatus.ENROLLED)
                .stream().map(e -> e.getStudent().getId()).toList();
        notificationService.broadcast(studentIds, "新作业发布",
                assignment.getTeachingClass().getCourse().getName() + " 发布了作业「" + assignment.getTitle() + "」",
                "ASSIGNMENT", "/assignments/" + assignment.getId());
    }

    @Transactional
    public void close(Long id) {
        Assignment assignment = getRequired(id);
        checkOwner(assignment, UserContext.currentUser());
        assignment.setStatus(AssignmentStatus.CLOSED);
        assignmentRepository.save(assignment);
    }

    @Transactional
    public void delete(Long id) {
        Assignment assignment = getRequired(id);
        checkOwner(assignment, UserContext.currentUser());
        submissionRepository.deleteAll(submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(id));
        discussionRepository.deleteAll(discussionRepository.findByAssignmentIdOrderByCreatedAtAsc(id));
        assignmentRepository.delete(assignment);
    }

    private void checkOwner(Assignment assignment, User current) {
        if (current.getRole() == Role.ADMIN) {
            return;
        }
        if (!assignment.getTeachingClass().getTeacher().getId().equals(current.getId())) {
            throw new BusinessException(403, "无权操作该作业");
        }
    }

    @Transactional(readOnly = true)
    public Assignment getRequired(Long id) {
        return assignmentRepository.findById(id).orElseThrow(() -> new BusinessException("作业不存在"));
    }

    /** 学生待办：未提交或未批阅 */
    @Transactional(readOnly = true)
    public Map<String, Object> todo() {
        User current = UserContext.currentUser();
        List<Map<String, Object>> pending = new ArrayList<>();
        for (TeachingClass tc : visibleClasses(current)) {
            for (Assignment a : assignmentRepository.findByTeachingClassIdOrderByDeadlineDesc(tc.getId())) {
                if (a.getStatus() != AssignmentStatus.PUBLISHED) {
                    continue;
                }
                Submission sub = submissionRepository
                        .findByAssignmentIdAndStudentId(a.getId(), current.getId()).orElse(null);
                if (sub == null && a.getDeadline() != null && a.getDeadline().isAfter(LocalDateTime.now())) {
                    pending.add(toMap(a, current));
                }
            }
        }
        pending.sort(Comparator.comparing(m -> String.valueOf(m.get("deadline"))));
        return Map.of("count", pending.size(), "items", pending.stream().limit(6).toList());
    }
}
