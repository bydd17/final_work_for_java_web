package com.example.homework.service;

import com.example.homework.common.DtoSupport;
import com.example.homework.domain.*;
import com.example.homework.domain.enums.*;
import com.example.homework.repository.*;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final UserRepository userRepository;
    private final MajorRepository majorRepository;
    private final ClazzRepository clazzRepository;
    private final CourseRepository courseRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;

    public StatsService(UserRepository userRepository, MajorRepository majorRepository, ClazzRepository clazzRepository,
                        CourseRepository courseRepository, TeachingClassRepository teachingClassRepository,
                        EnrollmentRepository enrollmentRepository, AssignmentRepository assignmentRepository,
                        SubmissionRepository submissionRepository) {
        this.userRepository = userRepository;
        this.majorRepository = majorRepository;
        this.clazzRepository = clazzRepository;
        this.courseRepository = courseRepository;
        this.teachingClassRepository = teachingClassRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        return switch (UserContext.currentRole()) {
            case ADMIN -> adminOverview();
            case TEACHER -> teacherOverview();
            case STUDENT -> studentOverview();
        };
    }

    private Map<String, Object> adminOverview() {
        List<User> students = userRepository.findByRole(Role.STUDENT);
        List<TeachingClass> allClasses = teachingClassRepository.findAll();
        List<Assignment> allAssignments = assignmentRepository.findAll();
        List<Submission> allSubmissions = submissionRepository.findAll();
        long graded = allSubmissions.stream().filter(s -> s.getStatus() == SubmissionStatus.GRADED).count();
        long pending = allSubmissions.stream().filter(s -> s.getStatus() == SubmissionStatus.SUBMITTED).count();

        Map<Long, Long> submittedByClass = new HashMap<>();
        Map<Long, Long> enrolledByClass = new HashMap<>();
        for (TeachingClass tc : allClasses) {
            enrolledByClass.put(tc.getId(), enrollmentRepository
                    .countByTeachingClassIdAndStatus(tc.getId(), EnrollmentStatus.ENROLLED));
        }
        for (Assignment a : allAssignments) {
            submittedByClass.merge(a.getTeachingClass().getId(),
                    submissionRepository.countByAssignmentId(a.getId()), Long::sum);
        }
        List<Map<String, Object>> classRates = allClasses.stream()
                .map(tc -> {
                    long enrolled = enrolledByClass.getOrDefault(tc.getId(), 0L);
                    long expected = allAssignments.stream()
                            .filter(a -> a.getTeachingClass().getId().equals(tc.getId())
                                    && a.getStatus() != AssignmentStatus.DRAFT).count() * enrolled;
                    long submitted = submittedByClass.getOrDefault(tc.getId(), 0L);
                    double rate = expected == 0 ? 0 : Math.round(submitted * 1000.0 / expected) / 10.0;
                    return DtoSupport.map(
                            "id", tc.getId(),
                            "name", tc.getName(),
                            "courseName", tc.getCourse().getName(),
                            "teacherName", tc.getTeacher().getName(),
                            "studentCount", enrolled,
                            "submitRate", rate);
                })
                .sorted((a, b) -> Double.compare((Double) b.get("submitRate"), (Double) a.get("submitRate")))
                .limit(8)
                .toList();

        List<Map<String, Object>> majorStats = majorRepository.findAll().stream()
                .map(m -> DtoSupport.map(
                        "name", m.getName(),
                        "studentCount", (long) userRepository.findAll().stream()
                                .filter(u -> u.getRole() == Role.STUDENT && u.getClazz() != null
                                        && u.getClazz().getMajor() != null
                                        && u.getClazz().getMajor().getId().equals(m.getId())).count(),
                        "classCount", clazzRepository.countByMajorId(m.getId()),
                        "courseCount", courseRepository.findByMajorId(m.getId()).size()))
                .toList();

        return DtoSupport.map(
                "studentCount", students.size(),
                "teacherCount", userRepository.countByRole(Role.TEACHER),
                "courseCount", courseRepository.count(),
                "classCount", clazzRepository.count(),
                "majorCount", majorRepository.count(),
                "teachingClassCount", allClasses.size(),
                "assignmentCount", allAssignments.size(),
                "publishedCount", allAssignments.stream()
                        .filter(a -> a.getStatus() == AssignmentStatus.PUBLISHED).count(),
                "submissionCount", allSubmissions.size(),
                "gradedCount", graded,
                "pendingCount", pending,
                "gradedRate", allSubmissions.isEmpty() ? 0
                        : Math.round(graded * 1000.0 / allSubmissions.size()) / 10.0,
                "lateCount", allSubmissions.stream().filter(s -> Boolean.TRUE.equals(s.getLate())).count(),
                "majorStats", majorStats,
                "classRates", classRates,
                "trend", submissionTrend(allSubmissions),
                "scoreBuckets", scoreBuckets(allSubmissions),
                "recentActivities", recentSubmissions(allSubmissions));
    }

    private Map<String, Object> teacherOverview() {
        Long teacherId = UserContext.currentUserId();
        List<TeachingClass> classes = teachingClassRepository.findByTeacherId(teacherId);
        List<Assignment> assignments = assignmentRepository.findByTeachingClassTeacherIdOrderByCreatedAtDesc(teacherId);
        List<Long> classIds = classes.stream().map(TeachingClass::getId).toList();
        List<Submission> submissions = classIds.isEmpty() ? List.of()
                : submissionRepository.findByAssignmentIdIn(assignments.stream().map(Assignment::getId).toList());
        Set<Long> studentIds = new HashSet<>();
        for (TeachingClass tc : classes) {
            enrollmentRepository.findByTeachingClassIdAndStatus(tc.getId(), EnrollmentStatus.ENROLLED)
                    .forEach(e -> studentIds.add(e.getStudent().getId()));
        }
        long pending = submissionRepository
                .countByAssignmentTeachingClassTeacherIdAndStatus(teacherId, SubmissionStatus.SUBMITTED);

        List<Map<String, Object>> classStats = classes.stream()
                .map(tc -> {
                    long enrolled = enrollmentRepository
                            .countByTeachingClassIdAndStatus(tc.getId(), EnrollmentStatus.ENROLLED);
                    List<Assignment> tcAssignments = assignments.stream()
                            .filter(a -> a.getTeachingClass().getId().equals(tc.getId())).toList();
                    long submitted = tcAssignments.stream()
                            .mapToLong(a -> submissionRepository.countByAssignmentId(a.getId())).sum();
                    long expected = tcAssignments.stream()
                            .filter(a -> a.getStatus() != AssignmentStatus.DRAFT).count() * enrolled;
                    double avg = submissions.stream()
                            .filter(s -> s.getAssignment().getTeachingClass().getId().equals(tc.getId())
                                    && s.getScore() != null)
                            .mapToDouble(Submission::getScore).average().orElse(0);
                    return DtoSupport.map(
                            "id", tc.getId(),
                            "name", tc.getCourse().getName(),
                            "clazzName", tc.getClazz() == null ? "" : tc.getClazz().getName(),
                            "studentCount", enrolled,
                            "assignmentCount", tcAssignments.size(),
                            "submitRate", expected == 0 ? 0 : Math.round(submitted * 1000.0 / expected) / 10.0,
                            "averageScore", Math.round(avg * 10) / 10.0);
                })
                .toList();

        return DtoSupport.map(
                "classCount", classes.size(),
                "studentCount", studentIds.size(),
                "assignmentCount", assignments.size(),
                "draftCount", assignments.stream().filter(a -> a.getStatus() == AssignmentStatus.DRAFT).count(),
                "pendingGrading", pending,
                "submissionCount", submissions.size(),
                "averageScore", submissions.stream().filter(s -> s.getScore() != null)
                        .mapToDouble(Submission::getScore).average().orElse(0),
                "classStats", classStats,
                "scoreBuckets", scoreBuckets(submissions),
                "recentAssignments", assignments.stream().limit(5).map(a -> DtoSupport.map(
                        "id", a.getId(),
                        "title", a.getTitle(),
                        "courseName", a.getTeachingClass().getCourse().getName(),
                        "status", a.getStatus().name(),
                        "statusLabel", a.getStatus().label(),
                        "deadline", DtoSupport.fmt(a.getDeadline()),
                        "submittedCount", submissionRepository.countByAssignmentId(a.getId()),
                        "studentCount", enrollmentRepository.countByTeachingClassIdAndStatus(
                                a.getTeachingClass().getId(), EnrollmentStatus.ENROLLED))).toList(),
                "trend", submissionTrend(submissions));
    }

    private Map<String, Object> studentOverview() {
        User student = UserContext.currentUser();
        List<Enrollment> enrollments = enrollmentRepository
                .findByStudentIdAndStatus(student.getId(), EnrollmentStatus.ENROLLED);
        List<TeachingClass> classes = enrollments.stream().map(Enrollment::getTeachingClass).toList();
        List<Assignment> assignments = classes.isEmpty() ? List.of()
                : assignmentRepository.findByTeachingClassIdInOrderByDeadlineDesc(
                        classes.stream().map(TeachingClass::getId).toList())
                .stream().filter(a -> a.getStatus() != AssignmentStatus.DRAFT).toList();
        List<Submission> submissions = submissionRepository.findByStudentIdOrderBySubmitTimeDesc(student.getId());
        Map<Long, Submission> byAssignment = submissions.stream()
                .collect(Collectors.toMap(s -> s.getAssignment().getId(), s -> s, (a, b) -> a));

        long graded = submissions.stream().filter(s -> s.getStatus() == SubmissionStatus.GRADED).count();
        long pendingSubmit = assignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PUBLISHED)
                .filter(a -> !byAssignment.containsKey(a.getId()))
                .filter(a -> a.getDeadline() != null && a.getDeadline().isAfter(LocalDateTime.now()))
                .count();

        double avgPercent = submissions.stream()
                .filter(s -> s.getScore() != null && s.getAssignment().getTotalScore() != null
                        && s.getAssignment().getTotalScore() > 0)
                .mapToDouble(s -> s.getScore() * 100.0 / s.getAssignment().getTotalScore())
                .average().orElse(0);

        List<Map<String, Object>> upcoming = assignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PUBLISHED)
                .filter(a -> a.getDeadline() != null && a.getDeadline().isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(Assignment::getDeadline))
                .limit(5)
                .map(a -> DtoSupport.map(
                        "id", a.getId(),
                        "title", a.getTitle(),
                        "courseName", a.getTeachingClass().getCourse().getName(),
                        "deadline", DtoSupport.fmt(a.getDeadline()),
                        "submitted", byAssignment.containsKey(a.getId()),
                        "typeLabel", a.getType().label()))
                .toList();

        List<Map<String, Object>> recentGrades = submissions.stream()
                .filter(s -> s.getScore() != null)
                .limit(5)
                .map(s -> DtoSupport.map(
                        "id", s.getId(),
                        "title", s.getAssignment().getTitle(),
                        "courseName", s.getAssignment().getTeachingClass().getCourse().getName(),
                        "score", s.getScore(),
                        "totalScore", s.getAssignment().getTotalScore(),
                        "gradedTime", DtoSupport.fmt(s.getGradedTime())))
                .toList();

        return DtoSupport.map(
                "courseCount", classes.size(),
                "assignmentCount", assignments.size(),
                "submittedCount", submissions.size(),
                "pendingSubmit", pendingSubmit,
                "gradedCount", graded,
                "averageScore", Math.round(avgPercent * 10) / 10.0,
                "upcoming", upcoming,
                "recentGrades", recentGrades);
    }

    private List<Map<String, Object>> submissionTrend(List<Submission> submissions) {
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            long count = submissions.stream()
                    .filter(s -> s.getSubmitTime() != null && s.getSubmitTime().toLocalDate().equals(day))
                    .count();
            trend.add(DtoSupport.map("date", day.getMonthValue() + "/" + day.getDayOfMonth(), "count", count));
        }
        return trend;
    }

    private List<Map<String, Object>> scoreBuckets(List<Submission> submissions) {
        String[] labels = {"不及格(<60)", "及格(60-69)", "中等(70-79)", "良好(80-89)", "优秀(90+)"};
        int[] counts = new int[5];
        for (Submission s : submissions) {
            if (s.getScore() == null || s.getAssignment().getTotalScore() == null
                    || s.getAssignment().getTotalScore() == 0) {
                continue;
            }
            double percent = s.getScore() * 100 / s.getAssignment().getTotalScore();
            int index = percent < 60 ? 0 : percent < 70 ? 1 : percent < 80 ? 2 : percent < 90 ? 3 : 4;
            counts[index]++;
        }
        List<Map<String, Object>> buckets = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            buckets.add(DtoSupport.map("label", labels[i], "count", counts[i]));
        }
        return buckets;
    }

    private List<Map<String, Object>> recentSubmissions(List<Submission> submissions) {
        return submissions.stream()
                .filter(s -> s.getSubmitTime() != null)
                .sorted(Comparator.comparing(Submission::getSubmitTime).reversed())
                .limit(8)
                .map(s -> DtoSupport.map(
                        "studentName", s.getStudent().getName(),
                        "clazzName", s.getStudent().getClazz() == null ? "" : s.getStudent().getClazz().getName(),
                        "assignmentTitle", s.getAssignment().getTitle(),
                        "courseName", s.getAssignment().getTeachingClass().getCourse().getName(),
                        "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                        "statusLabel", s.getStatus().label(),
                        "late", s.getLate()))
                .toList();
    }

    /** 学生成绩单：按课程汇总 */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> studentTranscript() {
        User student = UserContext.currentUser();
        List<Enrollment> enrollments = enrollmentRepository
                .findByStudentIdAndStatus(student.getId(), EnrollmentStatus.ENROLLED);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Enrollment e : enrollments) {
            TeachingClass tc = e.getTeachingClass();
            List<Assignment> assignments = assignmentRepository
                    .findByTeachingClassIdOrderByDeadlineDesc(tc.getId()).stream()
                    .filter(a -> a.getStatus() != AssignmentStatus.DRAFT).toList();
            List<Submission> subs = submissionRepository.findByStudentIdAndAssignmentIdIn(
                    student.getId(), assignments.stream().map(Assignment::getId).toList());
            double avg = subs.stream()
                    .filter(s -> s.getScore() != null && s.getAssignment().getTotalScore() != null
                            && s.getAssignment().getTotalScore() > 0)
                    .mapToDouble(s -> s.getScore() * 100.0 / s.getAssignment().getTotalScore())
                    .average().orElse(0);
            result.add(DtoSupport.map(
                    "teachingClassId", tc.getId(),
                    "courseName", tc.getCourse().getName(),
                    "courseCode", tc.getCourse().getCode(),
                    "credit", tc.getCourse().getCredit(),
                    "teacherName", tc.getTeacher().getName(),
                    "assignmentCount", assignments.size(),
                    "submittedCount", subs.size(),
                    "gradedCount", subs.stream().filter(s -> s.getStatus() == SubmissionStatus.GRADED).count(),
                    "average", Math.round(avg * 10) / 10.0,
                    "color", tc.getCourse().getColor()));
        }
        return result;
    }

    /** 导出教学班成绩单 CSV（UTF-8 带 BOM，Excel 直接打开无乱码） */
    @Transactional(readOnly = true)
    public ExportedCsv exportTeachingClassGrades(Long teachingClassId) {
        User current = UserContext.currentUser();
        TeachingClass tc = teachingClassRepository.findById(teachingClassId)
                .orElseThrow(() -> new com.example.homework.common.BusinessException("教学班不存在"));
        if (current.getRole() == Role.TEACHER && !tc.getTeacher().getId().equals(current.getId())) {
            throw new com.example.homework.common.BusinessException(403, "无权导出其他教师的成绩单");
        }
        List<Assignment> assignments = assignmentRepository.findByTeachingClassIdOrderByDeadlineDesc(teachingClassId)
                .stream()
                .filter(a -> a.getStatus() != AssignmentStatus.DRAFT)
                .sorted(Comparator.comparing(Assignment::getId))
                .toList();
        List<Enrollment> enrollments = enrollmentRepository
                .findByTeachingClassIdAndStatus(teachingClassId, EnrollmentStatus.ENROLLED);
        enrollments.sort(Comparator.comparing(e -> e.getStudent().getStudentNo() == null ? "" : e.getStudent().getStudentNo()));

        Map<Long, Map<Long, Submission>> subMatrix = new HashMap<>();
        for (Assignment a : assignments) {
            for (Submission s : submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(a.getId())) {
                subMatrix.computeIfAbsent(s.getStudent().getId(), k -> new HashMap<>()).put(a.getId(), s);
            }
        }

        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("学号,姓名,行政班级,已交次数,应交次数,百分制平均分");
        for (Assignment a : assignments) {
            sb.append(',').append(csvEscape(a.getTitle() + "(" + a.getTotalScore().intValue() + "分)"));
        }
        sb.append("\r\n");

        for (Enrollment e : enrollments) {
            User stu = e.getStudent();
            Map<Long, Submission> rowSubs = subMatrix.getOrDefault(stu.getId(), Map.of());
            int submittedCount = rowSubs.size();
            double avg = rowSubs.values().stream()
                    .filter(s -> s.getScore() != null && s.getAssignment().getTotalScore() != null
                            && s.getAssignment().getTotalScore() > 0)
                    .mapToDouble(s -> s.getScore() * 100.0 / s.getAssignment().getTotalScore())
                    .average().orElse(0.0);
            sb.append(csvEscape(stu.getStudentNo()))
                    .append(',').append(csvEscape(stu.getName()))
                    .append(',').append(csvEscape(stu.getClazz() == null ? "" : stu.getClazz().getName()))
                    .append(',').append(submittedCount)
                    .append(',').append(assignments.size())
                    .append(',').append(Math.round(avg * 10.0) / 10.0);
            for (Assignment a : assignments) {
                Submission s = rowSubs.get(a.getId());
                String cell = s == null ? "未提交" : (s.getScore() == null ? "待批阅" : String.valueOf(s.getScore()));
                sb.append(',').append(csvEscape(cell));
            }
            sb.append("\r\n");
        }
        String fileName = tc.getName().replaceAll("[\\\\/:*?\"<>|]", "_") + "_成绩单.csv";
        return new ExportedCsv(fileName, sb.toString());
    }

    public record ExportedCsv(String fileName, String content) {}

    private String csvEscape(String value) {
        if (value == null) return "";
        String v = value.replace("\"", "\"\"");
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v + "\"";
        }
        return v;
    }
}
