package com.example.homework;

import com.example.homework.domain.*;
import com.example.homework.domain.enums.*;
import com.example.homework.repository.*;
import com.example.homework.security.UserContext;
import com.example.homework.service.AssignmentService;
import com.example.homework.service.StatsService;
import com.example.homework.service.SubmissionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class FeatureUpgradeTest {

    @Autowired AssignmentRepository assignmentRepository;
    @Autowired AssignmentQuestionRepository questionRepository;
    @Autowired TestCaseRepository testCaseRepository;
    @Autowired SubmissionRepository submissionRepository;
    @Autowired UserRepository userRepository;
    @Autowired TeachingClassRepository teachingClassRepository;
    @Autowired AssignmentService assignmentService;
    @Autowired SubmissionService submissionService;
    @Autowired StatsService statsService;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("编程题支持在线调试与提交自动判题")
    void codingRunAndAutoJudge() {
        User student = userRepository.findByUsername("2023010101").orElseThrow();
        UserContext.set(student);

        List<Map<String, Object>> list = assignmentService.list(null, null, "PUBLISHED", "CODING");
        assertThat(list).isNotEmpty();
        Long assignId = (Long) list.get(0).get("id");
        List<TestCase> cases = testCaseRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignId);
        assertThat(cases).isNotEmpty();

        // 自定义调试：一段简单回显输入的 Java 代码
        String echoJava = """
                import java.util.*;
                public class Main {
                    public static void main(String[] args) {
                        Scanner sc = new Scanner(System.in);
                        if (sc.hasNextLine()) System.out.println(sc.nextLine());
                    }
                }
                """;
        Map<String, Object> customRes = assignmentService.runCode(assignId, echoJava, "java", "hello_judge", false);
        assertThat(customRes.get("status")).isEqualTo("OK");
        assertThat(String.valueOf(customRes.get("stdout")).trim()).isEqualTo("hello_judge");

        // 编译错误代码提交应识别为 COMPILE_ERROR
        Map<String, Object> subRes = submissionService.submit(assignId, "public class Main { broken }", "java", "Main.java", null);
        assertThat(subRes.get("judgeStatus")).isEqualTo("COMPILE_ERROR");
        assertThat(subRes.get("passedCases")).isEqualTo(0);
    }

    @Test
    @DisplayName("课后习题客观题自动批改与教师改答案一键重判")
    void objectiveAutoGradeAndRegrade() {
        User student = userRepository.findByUsername("2023010101").orElseThrow();
        UserContext.set(student);

        List<Map<String, Object>> list = assignmentService.list(null, null, "PUBLISHED", "EXERCISE");
        assertThat(list).isNotEmpty();
        Long assignId = (Long) list.get(0).get("id");

        List<AssignmentQuestion> questions = questionRepository.findByAssignmentIdOrderBySortOrderAscIdAsc(assignId);
        assertThat(questions).hasSize(5);

        // 学生全按标准答案提交，应直接自动批改满分
        StringBuilder json = new StringBuilder("{");
        for (int i = 0; i < questions.size(); i++) {
            AssignmentQuestion q = questions.get(i);
            String firstAns = q.getCorrectAnswer().split("\\|")[0];
            if (i > 0) json.append(",");
            json.append("\"").append(q.getId()).append("\":\"").append(firstAns).append("\"");
        }
        json.append("}");

        Map<String, Object> subRes = submissionService.submit(assignId, json.toString(), "json", null, null);
        assertThat(subRes.get("status")).isEqualTo("GRADED");
        assertThat(subRes.get("score")).isEqualTo(100.0);
        assertThat(subRes.get("passedCases")).isEqualTo(5);

        // 教师修改第 1 题正确答案并一键重判
        Assignment assignment = assignmentRepository.findById(assignId).orElseThrow();
        UserContext.set(assignment.getTeacher());
        AssignmentQuestion firstQ = questions.get(0);
        firstQ.setCorrectAnswer("D".equals(firstQ.getCorrectAnswer()) ? "A" : "D");
        questionRepository.save(firstQ);

        Map<String, Object> regradeRes = assignmentService.regradeAll(assignId);
        assertThat((Integer) regradeRes.get("updatedCount")).isGreaterThanOrEqualTo(1);

        Submission updated = submissionRepository.findByAssignmentIdAndStudentId(assignId, student.getId()).orElseThrow();
        assertThat(updated.getScore()).isLessThan(100.0);
        assertThat(updated.getPassedCases()).isEqualTo(4);
    }

    @Test
    @DisplayName("教学班成绩单支持 CSV 导出且包含全班学生")
    void exportCsvWorks() {
        User teacher = userRepository.findByUsername("t_zhang").orElseThrow();
        UserContext.set(teacher);
        List<TeachingClass> tcs = teachingClassRepository.findByTeacherId(teacher.getId());
        assertThat(tcs).isNotEmpty();

        StatsService.ExportedCsv csv = statsService.exportTeachingClassGrades(tcs.get(0).getId());
        assertThat(csv.fileName()).endsWith("_成绩单.csv");
        assertThat(csv.content()).contains("学号,姓名,行政班级");
    }
}
