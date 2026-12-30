package com.example.homework.service;

import com.example.homework.common.DtoSupport;
import com.example.homework.domain.AssignmentQuestion;
import com.example.homework.domain.Submission;
import com.example.homework.domain.enums.QuestionType;
import com.example.homework.domain.enums.SubmissionStatus;
import com.example.homework.repository.AssignmentQuestionRepository;
import com.example.homework.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 课后习题（单选/多选/判断/填空）自动批改与教师改答案一键重判服务
 */
@Service
public class ObjectiveGradeService {

    private final AssignmentQuestionRepository questionRepository;
    private final SubmissionRepository submissionRepository;
    private final ObjectMapper objectMapper;

    public ObjectiveGradeService(AssignmentQuestionRepository questionRepository,
                                 SubmissionRepository submissionRepository,
                                 ObjectMapper objectMapper) {
        this.questionRepository = questionRepository;
        this.submissionRepository = submissionRepository;
        this.objectMapper = objectMapper;
    }

    public record GradeResult(
            double autoScore,
            int correctCount,
            int totalCount,
            String detailJson,
            List<Map<String, Object>> details
    ) {}

    public GradeResult grade(List<AssignmentQuestion> questions, Map<String, String> answers, double assignmentTotalScore) {
        if (questions == null || questions.isEmpty()) {
            return new GradeResult(0.0, 0, 0, "[]", List.of());
        }
        double questionTotal = questions.stream()
                .mapToDouble(q -> q.getScore() != null && q.getScore() > 0 ? q.getScore() : 0.0)
                .sum();
        double earned = 0.0;
        int correctCount = 0;
        List<Map<String, Object>> details = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            AssignmentQuestion q = questions.get(i);
            String key = String.valueOf(q.getId());
            String studentAns = answers == null ? "" : answers.getOrDefault(key, answers.getOrDefault(String.valueOf(i + 1), ""));
            if (studentAns == null) {
                studentAns = "";
            }
            boolean correct = isCorrect(q.getType(), q.getCorrectAnswer(), studentAns);
            double qScore = q.getScore() != null && q.getScore() > 0 ? q.getScore() : 0.0;
            double got = correct ? qScore : 0.0;
            if (correct) {
                correctCount++;
                earned += got;
            }
            details.add(DtoSupport.map(
                    "index", i + 1,
                    "questionId", q.getId(),
                    "type", q.getType().name(),
                    "typeLabel", q.getType().label(),
                    "stem", q.getStem(),
                    "studentAnswer", studentAns.trim(),
                    "correctAnswer", q.getCorrectAnswer() == null ? "" : q.getCorrectAnswer(),
                    "correct", correct,
                    "score", got,
                    "fullScore", qScore,
                    "explanation", q.getExplanation() == null ? "" : q.getExplanation()
            ));
        }

        double finalScore = questionTotal > 0
                ? Math.round((earned / questionTotal) * assignmentTotalScore * 10.0) / 10.0
                : 0.0;
        return new GradeResult(finalScore, correctCount, questions.size(), toJson(details), details);
    }

    public Map<String, String> parseAnswers(String content) {
        if (content == null || content.isBlank()) {
            return Map.of();
        }
        String trimmed = content.trim();
        if (!trimmed.startsWith("{")) {
            return Map.of();
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(trimmed, new TypeReference<Map<String, Object>>() {});
            Map<String, String> result = new LinkedHashMap<>();
            for (Map.Entry<String, Object> e : raw.entrySet()) {
                if (e.getValue() instanceof Collection<?> col) {
                    result.put(e.getKey(), col.stream().map(String::valueOf).collect(Collectors.joining(",")));
                } else {
                    result.put(e.getKey(), e.getValue() == null ? "" : String.valueOf(e.getValue()));
                }
            }
            return result;
        } catch (Exception e) {
            return Map.of();
        }
    }

    /** 教师调整标准答案后，一键重判该作业下全部已提交记录 */
    @Transactional
    public int regradeAssignment(Long assignmentId, double assignmentTotalScore) {
        List<AssignmentQuestion> questions = questionRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignmentId);
        if (questions.isEmpty()) {
            return 0;
        }
        List<Submission> submissions = submissionRepository.findByAssignmentIdOrderBySubmitTimeAsc(assignmentId);
        int updated = 0;
        for (Submission sub : submissions) {
            Map<String, String> answers = parseAnswers(sub.getContent());
            if (answers.isEmpty()) {
                continue;
            }
            GradeResult res = grade(questions, answers, assignmentTotalScore);
            sub.setAutoScore(res.autoScore());
            sub.setScore(res.autoScore());
            sub.setPassedCases(res.correctCount());
            sub.setTotalCases(res.totalCount());
            sub.setJudgeStatus("AUTO_GRADED");
            sub.setJudgeDetail(res.detailJson());
            if (sub.getStatus() == SubmissionStatus.SUBMITTED) {
                sub.setStatus(SubmissionStatus.GRADED);
            }
            sub.setGradedTime(LocalDateTime.now());
            submissionRepository.save(sub);
            updated++;
        }
        return updated;
    }

    private boolean isCorrect(QuestionType type, String expectedRaw, String actualRaw) {
        String expected = expectedRaw == null ? "" : expectedRaw.trim();
        String actual = actualRaw == null ? "" : actualRaw.trim();
        if (expected.isEmpty() || actual.isEmpty()) {
            return false;
        }
        return switch (type) {
            case SINGLE -> normalizeChoice(expected).equals(normalizeChoice(actual));
            case MULTIPLE -> normalizeMultiChoice(expected).equals(normalizeMultiChoice(actual));
            case JUDGE -> normalizeJudge(expected).equals(normalizeJudge(actual));
            case BLANK -> {
                String normActual = normalizeBlank(actual);
                boolean matched = false;
                for (String candidate : expected.split("\\|")) {
                    if (normalizeBlank(candidate).equals(normActual)) {
                        matched = true;
                        break;
                    }
                }
                yield matched;
            }
        };
    }

    private String normalizeChoice(String s) {
        return s.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeMultiChoice(String s) {
        return Arrays.stream(s.toUpperCase(Locale.ROOT).split("[,，\\s]+"))
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
    }

    private String normalizeJudge(String s) {
        String v = s.trim().toUpperCase(Locale.ROOT);
        if (v.equals("T") || v.equals("TRUE") || v.equals("对") || v.equals("正确") || v.equals("√") || v.equals("1")) {
            return "TRUE";
        }
        if (v.equals("F") || v.equals("FALSE") || v.equals("错") || v.equals("错误") || v.equals("×") || v.equals("0")) {
            return "FALSE";
        }
        return v;
    }

    private String normalizeBlank(String s) {
        return s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }
}
