package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.Assignment;
import com.example.homework.domain.Enrollment;
import com.example.homework.domain.Submission;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.AssignmentStatus;
import com.example.homework.domain.enums.EnrollmentStatus;
import com.example.homework.domain.enums.Role;
import com.example.homework.domain.enums.SubmissionStatus;
import com.example.homework.repository.AssignmentRepository;
import com.example.homework.repository.EnrollmentRepository;
import com.example.homework.repository.SubmissionRepository;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NotificationService notificationService;

    public SubmissionService(SubmissionRepository submissionRepository, AssignmentRepository assignmentRepository,
                             EnrollmentRepository enrollmentRepository, NotificationService notificationService) {
        this.submissionRepository = submissionRepository;
        this.assignmentRepository = assignmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.notificationService = notificationService;
    }

    /** 学生提交 / 重新提交作业 */
    @Transactional
    public Map<String, Object> submit(Long assignmentId, String content, String codeLanguage, String fileName) {
        User student = UserContext.currentUser();
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException(403, "仅学生可提交作业");
        }
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException("作业不存在"));
        if (assignment.getStatus() == AssignmentStatus.DRAFT) {
            throw new BusinessException("作业尚未发布");
        }
        if (assignment.getStatus() == AssignmentStatus.CLOSED) {
            throw new BusinessException("作业已关闭，无法提交");
        }
        boolean enrolled = enrollmentRepository
                .findByTeachingClassIdAndStudentId(assignment.getTeachingClass().getId(), student.getId())
                .map(e -> e.getStatus() == EnrollmentStatus.ENROLLED).orElse(false);
        if (!enrolled) {
            throw new BusinessException(403, "未选修该课程，无法提交作业");
        }
        if (content == null || content.isBlank()) {
            throw new BusinessException("提交内容不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        boolean late = assignment.getDeadline() != null && now.isAfter(assignment.getDeadline());
        if (late && !Boolean.TRUE.equals(assignment.getAllowLate())) {
            throw new BusinessException("已超过截止时间且该作业不允许迟交");
        }

        Submission submission = submissionRepository
                .findByAssignmentIdAndStudentId(assignmentId, student.getId())
                .orElse(null);
        // 已批阅的提交不允许直接覆盖，否则会清空教师录入的分数与评语
        if (submission != null && submission.getStatus() == SubmissionStatus.GRADED) {
            throw new BusinessException("该作业已批阅，如需重新提交请先让教师退回");
        }
        if (submission == null) {
            submission = new Submission();
            submission.setAssignment(assignment);
            submission.setStudent(student);
            submission.setSubmitCount(0);
        }
        submission.setContent(content);
        submission.setCodeLanguage(codeLanguage == null ? "text" : codeLanguage);
        submission.setFileName(fileName);
        submission.setSubmitTime(now);
        submission.setLate(late);
        submission.setStatus(SubmissionStatus.SUBMITTED);
        submission.setSubmitCount((submission.getSubmitCount() == null ? 0 : submission.getSubmitCount()) + 1);
        submission.setScore(null);
        submission.setGradedTime(null);
        submission.setGrader(null);
        submission.setSimilarity(calculateSimilarity(assignmentId, content, submission.getId()));
        submissionRepository.save(submission);

        notificationService.send(assignment.getTeachingClass().getTeacher().getId(),
                "收到学生提交",
                student.getName() + " 提交了「" + assignment.getTitle() + "」",
                "ASSIGNMENT", "/grading/" + assignment.getId());

        return DtoSupport.map(
                "id", submission.getId(),
                "submitTime", DtoSupport.fmt(submission.getSubmitTime()),
                "late", submission.getLate(),
                "similarity", submission.getSimilarity(),
                "submitCount", submission.getSubmitCount());
    }

    /** 基于行集合的 Jaccard 相似度，用于演示查重能力 */
    private double calculateSimilarity(Long assignmentId, String content, Long selfId) {
        Set<String> target = shingles(content);
        if (target.isEmpty()) {
            return 0.0;
        }
        double max = 0;
        for (Submission other : submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(assignmentId)) {
            if (Objects.equals(other.getId(), selfId) || other.getContent() == null) {
                continue;
            }
            Set<String> source = shingles(other.getContent());
            if (source.isEmpty()) {
                continue;
            }
            long intersection = target.stream().filter(source::contains).count();
            long union = target.size() + source.size() - intersection;
            double score = union == 0 ? 0 : intersection * 100.0 / union;
            max = Math.max(max, score);
        }
        return Math.round(max * 10) / 10.0;
    }

    private Set<String> shingles(String content) {
        Set<String> set = new HashSet<>();
        if (content == null) {
            return set;
        }
        for (String line : content.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.length() >= 4) {
                set.add(trimmed);
            }
        }
        return set;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> mySubmissions() {
        Long studentId = UserContext.currentUserId();
        return submissionRepository.findByStudentIdOrderBySubmitTimeDesc(studentId).stream()
                .map(s -> DtoSupport.map(
                        "id", s.getId(),
                        "assignmentId", s.getAssignment().getId(),
                        "assignmentTitle", s.getAssignment().getTitle(),
                        "courseName", s.getAssignment().getTeachingClass().getCourse().getName(),
                        "totalScore", s.getAssignment().getTotalScore(),
                        "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                        "status", s.getStatus().name(),
                        "statusLabel", s.getStatus().label(),
                        "score", s.getScore(),
                        "late", s.getLate(),
                        "submitCount", s.getSubmitCount()))
                .toList();
    }

    /** 教师查看某次作业的全部提交情况（含未提交名单） */
    @Transactional(readOnly = true)
    public Map<String, Object> listByAssignment(Long assignmentId) {
        User current = UserContext.currentUser();
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException("作业不存在"));
        if (current.getRole() == Role.TEACHER
                && !assignment.getTeachingClass().getTeacher().getId().equals(current.getId())) {
            throw new BusinessException(403, "无权查看该作业的提交情况");
        }

        List<Submission> submissions = submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(assignmentId);
        List<Map<String, Object>> items = new ArrayList<>();
        Set<Long> submittedIds = new HashSet<>();
        for (Submission s : submissions) {
            submittedIds.add(s.getStudent().getId());
            items.add(DtoSupport.map(
                    "id", s.getId(),
                    "studentId", s.getStudent().getId(),
                    "studentName", s.getStudent().getName(),
                    "studentNo", s.getStudent().getStudentNo(),
                    "clazzName", s.getStudent().getClazz() == null ? null : s.getStudent().getClazz().getName(),
                    "content", s.getContent(),
                    "codeLanguage", s.getCodeLanguage(),
                    "fileName", s.getFileName(),
                    "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                    "submitCount", s.getSubmitCount(),
                    "late", s.getLate(),
                    "status", s.getStatus().name(),
                    "statusLabel", s.getStatus().label(),
                    "score", s.getScore(),
                    "comment", s.getComment(),
                    "gradedTime", DtoSupport.fmt(s.getGradedTime()),
                    "similarity", s.getSimilarity()));
        }

        List<Map<String, Object>> notSubmitted = new ArrayList<>();
        for (Enrollment e : enrollmentRepository.findByTeachingClassIdAndStatus(
                assignment.getTeachingClass().getId(), EnrollmentStatus.ENROLLED)) {
            if (!submittedIds.contains(e.getStudent().getId())) {
                notSubmitted.add(DtoSupport.map(
                        "studentId", e.getStudent().getId(),
                        "studentName", e.getStudent().getName(),
                        "studentNo", e.getStudent().getStudentNo(),
                        "clazzName", e.getStudent().getClazz() == null ? null : e.getStudent().getClazz().getName()));
            }
        }

        long graded = items.stream().filter(i -> "GRADED".equals(i.get("status"))).count();
        double avg = items.stream().map(i -> (Double) i.get("score")).filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue).average().orElse(0);
        return DtoSupport.map(
                "assignment", Map.of(
                        "id", assignment.getId(),
                        "title", assignment.getTitle(),
                        "totalScore", assignment.getTotalScore(),
                        "deadline", DtoSupport.fmt(assignment.getDeadline()),
                        "courseName", assignment.getTeachingClass().getCourse().getName(),
                        "className", assignment.getTeachingClass().getClazz() == null
                                ? "" : assignment.getTeachingClass().getClazz().getName(),
                        "typeLabel", assignment.getType().label()),
                "items", items,
                "notSubmitted", notSubmitted,
                "submittedCount", items.size(),
                "gradedCount", graded,
                "ungradedCount", items.size() - graded,
                "studentCount", items.size() + notSubmitted.size(),
                "averageScore", Math.round(avg * 10) / 10.0);
    }

    /** 教师批阅 */
    @Transactional
    public void grade(Long submissionId, Double score, String comment, String status) {
        User current = UserContext.currentUser();
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new BusinessException("提交记录不存在"));
        Assignment assignment = submission.getAssignment();
        if (current.getRole() == Role.TEACHER
                && !assignment.getTeachingClass().getTeacher().getId().equals(current.getId())) {
            throw new BusinessException(403, "无权批阅该作业");
        }
        if (score == null || score < 0 || score > assignment.getTotalScore()) {
            throw new BusinessException("分数需在 0 - " + assignment.getTotalScore() + " 之间");
        }
        submission.setScore(score);
        submission.setComment(comment);
        SubmissionStatus target = SubmissionStatus.GRADED;
        if (status != null && !status.isBlank()) {
            try {
                target = SubmissionStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BusinessException("批阅状态不合法：" + status);
            }
        }
        submission.setStatus(target);
        submission.setGradedTime(LocalDateTime.now());
        submission.setGrader(current);
        submissionRepository.save(submission);

        notificationService.send(submission.getStudent().getId(), "作业已批阅",
                "「" + assignment.getTitle() + "」得分 " + score + " / " + assignment.getTotalScore(),
                "GRADE", "/grades");
    }

    @Transactional
    public void returnForRevision(Long submissionId, String comment) {
        User current = UserContext.currentUser();
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new BusinessException("提交记录不存在"));
        if (current.getRole() == Role.TEACHER
                && !submission.getAssignment().getTeachingClass().getTeacher().getId().equals(current.getId())) {
            throw new BusinessException(403, "无权操作该提交");
        }
        submission.setStatus(SubmissionStatus.RETURNED);
        submission.setComment(comment);
        submission.setScore(null);
        submission.setGradedTime(LocalDateTime.now());
        submission.setGrader(current);
        submissionRepository.save(submission);
        notificationService.send(submission.getStudent().getId(), "作业被退回",
                "「" + submission.getAssignment().getTitle() + "」需要重新修改提交",
                "GRADE", "/assignments/" + submission.getAssignment().getId());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long submissionId) {
        User current = UserContext.currentUser();
        Submission s = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new BusinessException("提交记录不存在"));
        boolean owner = s.getStudent().getId().equals(current.getId());
        boolean teacher = s.getAssignment().getTeachingClass().getTeacher().getId().equals(current.getId());
        if (!owner && !teacher && current.getRole() != Role.ADMIN) {
            throw new BusinessException(403, "无权查看该提交");
        }
        return DtoSupport.map(
                "id", s.getId(),
                "assignmentId", s.getAssignment().getId(),
                "assignmentTitle", s.getAssignment().getTitle(),
                "courseName", s.getAssignment().getTeachingClass().getCourse().getName(),
                "totalScore", s.getAssignment().getTotalScore(),
                "studentName", s.getStudent().getName(),
                "studentNo", s.getStudent().getStudentNo(),
                "content", s.getContent(),
                "codeLanguage", s.getCodeLanguage(),
                "fileName", s.getFileName(),
                "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                "submitCount", s.getSubmitCount(),
                "late", s.getLate(),
                "status", s.getStatus().name(),
                "statusLabel", s.getStatus().label(),
                "score", s.getScore(),
                "comment", s.getComment(),
                "gradedTime", DtoSupport.fmt(s.getGradedTime()),
                "graderName", s.getGrader() == null ? null : s.getGrader().getName(),
                "similarity", s.getSimilarity());
    }
}
