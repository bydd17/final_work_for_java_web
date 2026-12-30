package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.*;
import com.example.homework.domain.enums.*;
import com.example.homework.repository.*;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NotificationService notificationService;
    private final TestCaseRepository testCaseRepository;
    private final AssignmentQuestionRepository questionRepository;
    private final CodeJudgeService codeJudgeService;
    private final ObjectiveGradeService objectiveGradeService;
    private final ObjectMapper objectMapper;

    public SubmissionService(SubmissionRepository submissionRepository,
                             AssignmentRepository assignmentRepository,
                             EnrollmentRepository enrollmentRepository,
                             NotificationService notificationService,
                             TestCaseRepository testCaseRepository,
                             AssignmentQuestionRepository questionRepository,
                             CodeJudgeService codeJudgeService,
                             ObjectiveGradeService objectiveGradeService,
                             ObjectMapper objectMapper) {
        this.submissionRepository = submissionRepository;
        this.assignmentRepository = assignmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.notificationService = notificationService;
        this.testCaseRepository = testCaseRepository;
        this.questionRepository = questionRepository;
        this.codeJudgeService = codeJudgeService;
        this.objectiveGradeService = objectiveGradeService;
        this.objectMapper = objectMapper;
    }

    /** 兼容原有 4 参调用签名 */
    @Transactional
    public Map<String, Object> submit(Long assignmentId, String content, String codeLanguage, String fileName) {
        return submit(assignmentId, content, codeLanguage, fileName, null);
    }

    /** 学生提交 / 重新提交作业 */
    @Transactional
    public Map<String, Object> submit(Long assignmentId, String content, String codeLanguage,
                                      String fileName, String filePath) {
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
        boolean hasFile = filePath != null && !filePath.isBlank();
        if ((content == null || content.isBlank()) && !hasFile) {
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
        if (submission != null && submission.getStatus() == SubmissionStatus.GRADED) {
            throw new BusinessException("该作业已批阅，如需重新提交请先让教师退回");
        }
        if (submission == null) {
            submission = new Submission();
            submission.setAssignment(assignment);
            submission.setStudent(student);
            submission.setSubmitCount(0);
        }
        submission.setContent(content == null ? "" : content);
        submission.setCodeLanguage(codeLanguage == null || codeLanguage.isBlank() ? "text" : codeLanguage);
        submission.setFileName(fileName);
        submission.setFilePath(filePath);
        submission.setSubmitTime(now);
        submission.setLate(late);
        submission.setStatus(SubmissionStatus.SUBMITTED);
        submission.setSubmitCount((submission.getSubmitCount() == null ? 0 : submission.getSubmitCount()) + 1);
        submission.setScore(null);
        submission.setGradedTime(null);
        submission.setGrader(null);
        submission.setJudgeStatus(null);
        submission.setPassedCases(null);
        submission.setTotalCases(null);
        submission.setAutoScore(null);
        submission.setJudgeDetail(null);
        submission.setMatchedSubmissionId(null);
        submission.setMatchedStudentName(null);

        // 1) 编程题自动跑测试用例
        if (assignment.getType() == AssignmentType.CODING) {
            List<TestCase> cases = testCaseRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignmentId);
            if (!cases.isEmpty()) {
                CodeJudgeService.JudgeSummary summary = codeJudgeService.judgeAll(
                        submission.getContent(), submission.getCodeLanguage(), cases, assignment.getTotalScore());
                submission.setJudgeStatus(summary.status());
                submission.setPassedCases(summary.passedCases());
                submission.setTotalCases(summary.totalCases());
                submission.setAutoScore(summary.autoScore());
                submission.setJudgeDetail(summary.detailJson());
            }
        }

        // 2) 课后习题客观题自动批改
        boolean autoGradedObjective = false;
        if (assignment.getType() == AssignmentType.EXERCISE) {
            List<AssignmentQuestion> questions = questionRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignmentId);
            Map<String, String> answers = objectiveGradeService.parseAnswers(submission.getContent());
            if (!questions.isEmpty() && !answers.isEmpty()) {
                ObjectiveGradeService.GradeResult result = objectiveGradeService.grade(
                        questions, answers, assignment.getTotalScore());
                submission.setJudgeStatus("AUTO_GRADED");
                submission.setPassedCases(result.correctCount());
                submission.setTotalCases(result.totalCount());
                submission.setAutoScore(result.autoScore());
                submission.setScore(result.autoScore());
                submission.setJudgeDetail(result.detailJson());
                submission.setStatus(SubmissionStatus.GRADED);
                submission.setGradedTime(now);
                submission.setComment("系统自动批改：答对 " + result.correctCount() + " / " + result.totalCount() + " 题");
                autoGradedObjective = true;
            }
        }

        // 3) 文本/代码查重（客观题结构化 JSON 不查重）
        if (autoGradedObjective) {
            submission.setSimilarity(0.0);
        } else {
            SimilarityMatch match = calculateSimilarity(assignmentId, submission.getContent(), submission.getId());
            submission.setSimilarity(match.similarity());
            submission.setMatchedSubmissionId(match.matchedId());
            submission.setMatchedStudentName(match.matchedStudentName());
        }

        submissionRepository.save(submission);

        notificationService.send(assignment.getTeachingClass().getTeacher().getId(),
                "收到学生提交",
                student.getName() + " 提交了「" + assignment.getTitle() + "」",
                "ASSIGNMENT", "/grading?assignmentId=" + assignment.getId());

        return DtoSupport.map(
                "id", submission.getId(),
                "submitTime", DtoSupport.fmt(submission.getSubmitTime()),
                "late", submission.getLate(),
                "similarity", submission.getSimilarity(),
                "submitCount", submission.getSubmitCount(),
                "status", submission.getStatus().name(),
                "score", submission.getScore(),
                "judgeStatus", submission.getJudgeStatus(),
                "passedCases", submission.getPassedCases(),
                "totalCases", submission.getTotalCases(),
                "autoScore", submission.getAutoScore(),
                "judgeDetail", parseJsonList(submission.getJudgeDetail()));
    }

    private record SimilarityMatch(double similarity, Long matchedId, String matchedStudentName) {}

    /** 基于去注释/去空白行集合的 Jaccard 相似度，并记录最高雷同对象 */
    private SimilarityMatch calculateSimilarity(Long assignmentId, String content, Long selfId) {
        Set<String> target = shingles(content);
        if (target.isEmpty()) {
            return new SimilarityMatch(0.0, null, null);
        }
        double max = 0;
        Long matchedId = null;
        String matchedName = null;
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
            if (score > max) {
                max = score;
                matchedId = other.getId();
                matchedName = other.getStudent().getName();
            }
        }
        double rounded = Math.round(max * 10) / 10.0;
        return rounded > 0 ? new SimilarityMatch(rounded, matchedId, matchedName) : new SimilarityMatch(0.0, null, null);
    }

    private Set<String> shingles(String content) {
        Set<String> set = new HashSet<>();
        if (content == null) {
            return set;
        }
        for (String line : content.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("//") || trimmed.startsWith("#") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                continue;
            }
            String compact = trimmed.replaceAll("\\s+", " ");
            if (compact.length() >= 4) {
                set.add(compact);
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
                        "assignmentType", s.getAssignment().getType().name(),
                        "courseName", s.getAssignment().getTeachingClass().getCourse().getName(),
                        "totalScore", s.getAssignment().getTotalScore(),
                        "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                        "status", s.getStatus().name(),
                        "statusLabel", s.getStatus().label(),
                        "score", s.getScore(),
                        "autoScore", s.getAutoScore(),
                        "judgeStatus", s.getJudgeStatus(),
                        "passedCases", s.getPassedCases(),
                        "totalCases", s.getTotalCases(),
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
                    "filePath", s.getFilePath(),
                    "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                    "submitCount", s.getSubmitCount(),
                    "late", s.getLate(),
                    "status", s.getStatus().name(),
                    "statusLabel", s.getStatus().label(),
                    "score", s.getScore(),
                    "comment", s.getComment(),
                    "gradedTime", DtoSupport.fmt(s.getGradedTime()),
                    "similarity", s.getSimilarity(),
                    "matchedSubmissionId", s.getMatchedSubmissionId(),
                    "matchedStudentName", s.getMatchedStudentName(),
                    "judgeStatus", s.getJudgeStatus(),
                    "passedCases", s.getPassedCases(),
                    "totalCases", s.getTotalCases(),
                    "autoScore", s.getAutoScore(),
                    "judgeDetail", parseJsonList(s.getJudgeDetail())));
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
                "assignment", DtoSupport.map(
                        "id", assignment.getId(),
                        "title", assignment.getTitle(),
                        "type", assignment.getType().name(),
                        "typeLabel", assignment.getType().label(),
                        "totalScore", assignment.getTotalScore(),
                        "deadline", DtoSupport.fmt(assignment.getDeadline()),
                        "teachingClassId", assignment.getTeachingClass().getId(),
                        "teachingClassName", assignment.getTeachingClass().getName(),
                        "courseName", assignment.getTeachingClass().getCourse().getName(),
                        "className", assignment.getTeachingClass().getClazz() == null
                                ? "" : assignment.getTeachingClass().getClazz().getName()),
                "items", items,
                "notSubmitted", notSubmitted,
                "submittedCount", items.size(),
                "gradedCount", graded,
                "ungradedCount", items.size() - graded,
                "studentCount", items.size() + notSubmitted.size(),
                "averageScore", Math.round(avg * 10) / 10.0);
    }

    /** 查重双栏对比 */
    @Transactional(readOnly = true)
    public Map<String, Object> compare(Long submissionId) {
        User current = UserContext.currentUser();
        Submission currentSub = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new BusinessException("提交记录不存在"));
        if (current.getRole() == Role.TEACHER
                && !currentSub.getAssignment().getTeachingClass().getTeacher().getId().equals(current.getId())) {
            throw new BusinessException(403, "无权查看该作业的查重对比");
        }
        Submission matched = null;
        if (currentSub.getMatchedSubmissionId() != null) {
            matched = submissionRepository.findById(currentSub.getMatchedSubmissionId()).orElse(null);
        }
        if (matched == null) {
            SimilarityMatch recalculated = calculateSimilarity(
                    currentSub.getAssignment().getId(), currentSub.getContent(), currentSub.getId());
            if (recalculated.matchedId() != null) {
                matched = submissionRepository.findById(recalculated.matchedId()).orElse(null);
            }
        }
        return DtoSupport.map(
                "similarity", currentSub.getSimilarity(),
                "current", DtoSupport.map(
                        "id", currentSub.getId(),
                        "studentName", currentSub.getStudent().getName(),
                        "studentNo", currentSub.getStudent().getStudentNo(),
                        "submitTime", DtoSupport.fmt(currentSub.getSubmitTime()),
                        "content", currentSub.getContent() == null ? "" : currentSub.getContent()),
                "matched", matched == null ? null : DtoSupport.map(
                        "id", matched.getId(),
                        "studentName", matched.getStudent().getName(),
                        "studentNo", matched.getStudent().getStudentNo(),
                        "submitTime", DtoSupport.fmt(matched.getSubmitTime()),
                        "content", matched.getContent() == null ? "" : matched.getContent()));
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
                "assignmentType", s.getAssignment().getType().name(),
                "courseName", s.getAssignment().getTeachingClass().getCourse().getName(),
                "totalScore", s.getAssignment().getTotalScore(),
                "studentName", s.getStudent().getName(),
                "studentNo", s.getStudent().getStudentNo(),
                "content", s.getContent(),
                "codeLanguage", s.getCodeLanguage(),
                "fileName", s.getFileName(),
                "filePath", s.getFilePath(),
                "submitTime", DtoSupport.fmt(s.getSubmitTime()),
                "submitCount", s.getSubmitCount(),
                "late", s.getLate(),
                "status", s.getStatus().name(),
                "statusLabel", s.getStatus().label(),
                "score", s.getScore(),
                "comment", s.getComment(),
                "gradedTime", DtoSupport.fmt(s.getGradedTime()),
                "graderName", s.getGrader() == null ? null : s.getGrader().getName(),
                "similarity", s.getSimilarity(),
                "matchedSubmissionId", s.getMatchedSubmissionId(),
                "matchedStudentName", s.getMatchedStudentName(),
                "judgeStatus", s.getJudgeStatus(),
                "passedCases", s.getPassedCases(),
                "totalCases", s.getTotalCases(),
                "autoScore", s.getAutoScore(),
                "judgeDetail", parseJsonList(s.getJudgeDetail()));
    }

    private List<Map<String, Object>> parseJsonList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
