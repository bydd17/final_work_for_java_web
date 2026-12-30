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

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;
    private final DiscussionRepository discussionRepository;
    private final NotificationService notificationService;
    private final TestCaseRepository testCaseRepository;
    private final AssignmentQuestionRepository questionRepository;
    private final CodeJudgeService codeJudgeService;
    private final ObjectiveGradeService objectiveGradeService;
    private final ObjectMapper objectMapper;

    public AssignmentService(AssignmentRepository assignmentRepository,
                             TeachingClassRepository teachingClassRepository,
                             EnrollmentRepository enrollmentRepository,
                             SubmissionRepository submissionRepository,
                             DiscussionRepository discussionRepository,
                             NotificationService notificationService,
                             TestCaseRepository testCaseRepository,
                             AssignmentQuestionRepository questionRepository,
                             CodeJudgeService codeJudgeService,
                             ObjectiveGradeService objectiveGradeService,
                             ObjectMapper objectMapper) {
        this.assignmentRepository = assignmentRepository;
        this.teachingClassRepository = teachingClassRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.submissionRepository = submissionRepository;
        this.discussionRepository = discussionRepository;
        this.notificationService = notificationService;
        this.testCaseRepository = testCaseRepository;
        this.questionRepository = questionRepository;
        this.codeJudgeService = codeJudgeService;
        this.objectiveGradeService = objectiveGradeService;
        this.objectMapper = objectMapper;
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
        int testCaseCount = testCaseRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(a.getId()).size();
        int questionCount = questionRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(a.getId()).size();

        Map<String, Object> map = DtoSupport.map(
                "id", a.getId(),
                "title", a.getTitle(),
                "description", a.getDescription(),
                "requirement", a.getRequirement(),
                "type", a.getType().name(),
                "typeLabel", a.getType().label(),
                "totalScore", a.getTotalScore(),
                "allowLate", a.getAllowLate(),
                "starterCode", a.getStarterCode(),
                "defaultLanguage", a.getDefaultLanguage() == null ? "java" : a.getDefaultLanguage(),
                "showAnswerAfterSubmit", !Boolean.FALSE.equals(a.getShowAnswerAfterSubmit()),
                "testCaseCount", testCaseCount,
                "questionCount", questionCount,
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

        Submission mySub = current.getRole() == Role.STUDENT
                ? submissionRepository.findByAssignmentIdAndStudentId(id, current.getId()).orElse(null)
                : null;

        // 编程题测试用例（学生端仅返回公开样例，教师/管理员返回全部）
        List<TestCase> allCases = testCaseRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(id);
        List<Map<String, Object>> caseDtos = allCases.stream()
                .filter(c -> current.getRole() != Role.STUDENT || Boolean.TRUE.equals(c.getSample()))
                .map(c -> DtoSupport.map(
                        "id", c.getId(),
                        "sortOrder", c.getSortOrder(),
                        "inputData", c.getInputData() == null ? "" : c.getInputData(),
                        "expectedOutput", c.getExpectedOutput() == null ? "" : c.getExpectedOutput(),
                        "scoreWeight", c.getScoreWeight(),
                        "sample", Boolean.TRUE.equals(c.getSample()),
                        "timeLimitMs", c.getTimeLimitMs()))
                .toList();
        map.put("testCases", caseDtos);

        // 课后习题题目列表（学生提交前隐藏标准答案与解析）
        boolean revealAnswer = current.getRole() != Role.STUDENT
                || (mySub != null && !Boolean.FALSE.equals(assignment.getShowAnswerAfterSubmit()));
        List<AssignmentQuestion> questions = questionRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(id);
        List<Map<String, Object>> questionDtos = questions.stream().map(q -> {
            Map<String, Object> qm = DtoSupport.map(
                    "id", q.getId(),
                    "sortOrder", q.getSortOrder(),
                    "type", q.getType().name(),
                    "typeLabel", q.getType().label(),
                    "stem", q.getStem(),
                    "options", parseOptions(q.getOptionsJson()),
                    "score", q.getScore());
            if (revealAnswer) {
                qm.put("correctAnswer", q.getCorrectAnswer() == null ? "" : q.getCorrectAnswer());
                qm.put("explanation", q.getExplanation() == null ? "" : q.getExplanation());
            }
            return qm;
        }).toList();
        map.put("questions", questionDtos);

        if (current.getRole() == Role.STUDENT) {
            map.put("mySubmission", mySub == null ? null : DtoSupport.map(
                    "id", mySub.getId(),
                    "content", mySub.getContent() == null ? "" : mySub.getContent(),
                    "codeLanguage", mySub.getCodeLanguage() == null ? "" : mySub.getCodeLanguage(),
                    "fileName", mySub.getFileName() == null ? "" : mySub.getFileName(),
                    "filePath", mySub.getFilePath() == null ? "" : mySub.getFilePath(),
                    "submitTime", mySub.getSubmitTime() == null ? "" : DtoSupport.fmt(mySub.getSubmitTime()),
                    "status", mySub.getStatus().name(),
                    "score", mySub.getScore() == null ? -1 : mySub.getScore(),
                    "comment", mySub.getComment() == null ? "" : mySub.getComment(),
                    "submitCount", mySub.getSubmitCount() == null ? 1 : mySub.getSubmitCount(),
                    "late", Boolean.TRUE.equals(mySub.getLate()),
                    "judgeStatus", mySub.getJudgeStatus(),
                    "passedCases", mySub.getPassedCases(),
                    "totalCases", mySub.getTotalCases(),
                    "autoScore", mySub.getAutoScore(),
                    "judgeDetail", parseJsonList(mySub.getJudgeDetail())));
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
        if (!(parsedTotal > 0)) {
            throw new BusinessException("作业满分必须大于 0");
        }
        assignment.setTotalScore(parsedTotal);
        Object allowLate = body.get("allowLate");
        assignment.setAllowLate(allowLate == null || Boolean.parseBoolean(String.valueOf(allowLate)));
        if (body.containsKey("starterCode")) {
            assignment.setStarterCode((String) body.get("starterCode"));
        }
        if (body.containsKey("defaultLanguage") && body.get("defaultLanguage") != null) {
            assignment.setDefaultLanguage(String.valueOf(body.get("defaultLanguage")));
        }
        if (body.containsKey("showAnswerAfterSubmit") && body.get("showAnswerAfterSubmit") != null) {
            assignment.setShowAnswerAfterSubmit(Boolean.parseBoolean(String.valueOf(body.get("showAnswerAfterSubmit"))));
        }
        Object deadline = body.get("deadline");
        if (deadline == null || String.valueOf(deadline).isBlank()) {
            throw new BusinessException("请设置截止时间");
        }
        assignment.setDeadline(parseDateTime(String.valueOf(deadline)));
        if (assignment.getPublishTime() == null) {
            assignment.setPublishTime(LocalDateTime.now());
        }
        assignmentRepository.save(assignment);

        if (body.get("testCases") instanceof List<?> rawCases) {
            saveTestCases(assignment, rawCases);
        }
        if (body.get("questions") instanceof List<?> rawQuestions) {
            saveQuestions(assignment, rawQuestions);
        }
        return toMap(assignment, current);
    }

    private void saveTestCases(Assignment assignment, List<?> rawCases) {
        testCaseRepository.deleteByAssignmentId(assignment.getId());
        int order = 1;
        for (Object item : rawCases) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            TestCase tc = new TestCase();
            tc.setAssignment(assignment);
            tc.setSortOrder(order++);
            tc.setInputData(m.get("inputData") == null ? "" : String.valueOf(m.get("inputData")));
            tc.setExpectedOutput(m.get("expectedOutput") == null ? "" : String.valueOf(m.get("expectedOutput")));
            tc.setScoreWeight(m.get("scoreWeight") == null ? 1.0 : Double.parseDouble(String.valueOf(m.get("scoreWeight"))));
            tc.setSample(Boolean.parseBoolean(String.valueOf(m.get("sample"))));
            tc.setTimeLimitMs(m.get("timeLimitMs") == null ? 3000 : Integer.parseInt(String.valueOf(m.get("timeLimitMs"))));
            testCaseRepository.save(tc);
        }
    }

    private void saveQuestions(Assignment assignment, List<?> rawQuestions) {
        List<AssignmentQuestion> existing = questionRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignment.getId());
        Map<Long, AssignmentQuestion> existingById = new HashMap<>();
        for (AssignmentQuestion q : existing) {
            existingById.put(q.getId(), q);
        }
        Set<Long> keptIds = new HashSet<>();
        int order = 1;
        for (Object item : rawQuestions) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            Long qId = m.get("id") == null || String.valueOf(m.get("id")).isBlank()
                    ? null : Long.valueOf(String.valueOf(m.get("id")));
            AssignmentQuestion q = (qId != null && existingById.containsKey(qId))
                    ? existingById.get(qId) : new AssignmentQuestion();
            q.setAssignment(assignment);
            q.setSortOrder(order++);
            String typeStr = m.get("type") == null ? "SINGLE" : String.valueOf(m.get("type")).trim().toUpperCase();
            try {
                q.setType(QuestionType.valueOf(typeStr));
            } catch (IllegalArgumentException e) {
                throw new BusinessException("未知题目类型：" + typeStr);
            }
            String stem = m.get("stem") == null ? "" : String.valueOf(m.get("stem")).trim();
            if (stem.isEmpty()) {
                throw new BusinessException("题目题干不能为空");
            }
            q.setStem(stem);
            if (m.get("options") instanceof List<?> optList) {
                try {
                    q.setOptionsJson(objectMapper.writeValueAsString(optList));
                } catch (Exception e) {
                    q.setOptionsJson("[]");
                }
            } else if (m.get("optionsJson") != null) {
                q.setOptionsJson(String.valueOf(m.get("optionsJson")));
            } else {
                q.setOptionsJson("[]");
            }
            q.setCorrectAnswer(m.get("correctAnswer") == null ? "" : String.valueOf(m.get("correctAnswer")).trim());
            q.setScore(m.get("score") == null ? 20.0 : Double.parseDouble(String.valueOf(m.get("score"))));
            q.setExplanation(m.get("explanation") == null ? "" : String.valueOf(m.get("explanation")));
            questionRepository.save(q);
            keptIds.add(q.getId());
        }
        for (AssignmentQuestion old : existing) {
            if (!keptIds.contains(old.getId())) {
                questionRepository.delete(old);
            }
        }
    }

    /** 在线运行调试编程题（支持自定义输入或一键运行公开样例） */
    @Transactional(readOnly = true)
    public Map<String, Object> runCode(Long assignmentId, String code, String language, String customInput, boolean useSamples) {
        User current = UserContext.currentUser();
        Assignment assignment = getRequired(assignmentId);
        checkVisible(assignment, current);
        String lang = (language == null || language.isBlank()) ? assignment.getDefaultLanguage() : language;

        if (!useSamples) {
            CodeJudgeService.RunResult res = codeJudgeService.runOnce(code, lang, customInput == null ? "" : customInput, 3000);
            return DtoSupport.map(
                    "mode", "CUSTOM",
                    "status", res.status(),
                    "stdout", res.stdout(),
                    "stderr", res.stderr(),
                    "durationMs", res.durationMs(),
                    "exitCode", res.exitCode());
        }

        List<TestCase> allCases = testCaseRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignmentId);
        List<TestCase> targets = current.getRole() == Role.STUDENT
                ? allCases.stream().filter(c -> Boolean.TRUE.equals(c.getSample())).toList()
                : allCases;
        if (targets.isEmpty()) {
            CodeJudgeService.RunResult res = codeJudgeService.runOnce(code, lang, customInput == null ? "" : customInput, 3000);
            return DtoSupport.map(
                    "mode", "CUSTOM",
                    "status", res.status(),
                    "stdout", res.stdout(),
                    "stderr", res.stderr(),
                    "durationMs", res.durationMs(),
                    "exitCode", res.exitCode());
        }
        CodeJudgeService.JudgeSummary summary = codeJudgeService.judgeAll(code, lang, targets, assignment.getTotalScore());
        return DtoSupport.map(
                "mode", "SAMPLES",
                "status", summary.status(),
                "passedCases", summary.passedCases(),
                "totalCases", summary.totalCases(),
                "autoScore", summary.autoScore(),
                "details", summary.details());
    }

    /** 教师调整标准答案或测试用例后，一键重判该作业下全部提交 */
    @Transactional
    public Map<String, Object> regradeAll(Long assignmentId) {
        Assignment assignment = getRequired(assignmentId);
        checkOwner(assignment, UserContext.currentUser());

        if (assignment.getType() == AssignmentType.EXERCISE) {
            int updated = objectiveGradeService.regradeAssignment(assignmentId, assignment.getTotalScore());
            return DtoSupport.map("updatedCount", updated, "type", "EXERCISE");
        }
        if (assignment.getType() == AssignmentType.CODING) {
            List<TestCase> cases = testCaseRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignmentId);
            if (cases.isEmpty()) {
                throw new BusinessException("该编程题尚未配置测试用例");
            }
            List<Submission> subs = submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(assignmentId);
            int updated = 0;
            for (Submission s : subs) {
                CodeJudgeService.JudgeSummary summary = codeJudgeService.judgeAll(
                        s.getContent(), s.getCodeLanguage(), cases, assignment.getTotalScore());
                s.setJudgeStatus(summary.status());
                s.setPassedCases(summary.passedCases());
                s.setTotalCases(summary.totalCases());
                s.setAutoScore(summary.autoScore());
                s.setJudgeDetail(summary.detailJson());
                submissionRepository.save(s);
                updated++;
            }
            return DtoSupport.map("updatedCount", updated, "type", "CODING");
        }
        throw new BusinessException("仅编程题与课后习题支持自动重判");
    }

    /** 一键提醒全部未提交学生 */
    @Transactional
    public Map<String, Object> remindNotSubmitted(Long assignmentId) {
        Assignment assignment = getRequired(assignmentId);
        checkOwner(assignment, UserContext.currentUser());
        Set<Long> submittedIds = new HashSet<>();
        for (Submission s : submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(assignmentId)) {
            submittedIds.add(s.getStudent().getId());
        }
        List<Long> missingStudentIds = enrollmentRepository
                .findByTeachingClassIdAndStatus(assignment.getTeachingClass().getId(), EnrollmentStatus.ENROLLED)
                .stream()
                .map(e -> e.getStudent().getId())
                .filter(uid -> !submittedIds.contains(uid))
                .toList();
        if (!missingStudentIds.isEmpty()) {
            notificationService.broadcast(missingStudentIds, "作业提交提醒",
                    "教师提醒你尽快提交「" + assignment.getTitle() + "」（截止时间：" + DtoSupport.fmt(assignment.getDeadline()) + "）",
                    "ASSIGNMENT", "/assignments/" + assignment.getId());
        }
        return DtoSupport.map("remindedCount", missingStudentIds.size());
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
        testCaseRepository.deleteByAssignmentId(id);
        questionRepository.deleteByAssignmentId(id);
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

    private List<String> parseOptions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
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
