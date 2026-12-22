package com.example.homework;

import com.example.homework.common.ApiResponse;
import com.example.homework.common.BusinessException;
import com.example.homework.common.GlobalExceptionHandler;
import com.example.homework.controller.SubmissionController;
import com.example.homework.domain.Assignment;
import com.example.homework.domain.Clazz;
import com.example.homework.domain.Course;
import com.example.homework.domain.Enrollment;
import com.example.homework.domain.Submission;
import com.example.homework.domain.TeachingClass;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.AssignmentStatus;
import com.example.homework.domain.enums.AssignmentType;
import com.example.homework.domain.enums.EnrollmentStatus;
import com.example.homework.domain.enums.Role;
import com.example.homework.domain.enums.SubmissionStatus;
import com.example.homework.repository.AssignmentRepository;
import com.example.homework.repository.ClazzRepository;
import com.example.homework.repository.CourseRepository;
import com.example.homework.repository.EnrollmentRepository;
import com.example.homework.repository.SubmissionRepository;
import com.example.homework.repository.TeachingClassRepository;
import com.example.homework.repository.UserRepository;
import com.example.homework.security.UserContext;
import com.example.homework.service.AnnouncementService;
import com.example.homework.service.AssignmentService;
import com.example.homework.service.CourseService;
import com.example.homework.service.OrgService;
import com.example.homework.service.StatsService;
import com.example.homework.service.SubmissionService;
import com.example.homework.service.TeachingClassService;
import com.example.homework.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 缺陷回归测试：每个用例对应一处已确认的代码缺陷，修复前必然失败。
 */
@SpringBootTest
@Transactional
class BugRegressionTest {

    @Autowired private UserRepository userRepository;
    @Autowired private ClazzRepository clazzRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private TeachingClassRepository teachingClassRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private SubmissionRepository submissionRepository;
    @Autowired private UserService userService;
    @Autowired private CourseService courseService;
    @Autowired private OrgService orgService;
    @Autowired private TeachingClassService teachingClassService;
    @Autowired private SubmissionService submissionService;
    @Autowired private AnnouncementService announcementService;
    @Autowired private AssignmentService assignmentService;
    @Autowired private StatsService statsService;
    @Autowired private SubmissionController submissionController;
    @Autowired private EntityManager entityManager;

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    private User user(String username) {
        return userRepository.findByUsername(username).orElseThrow();
    }

    @Test
    @DisplayName("教师不得通过 PUT 教学班把他人教学班改到自己名下")
    void teacherCannotTakeOverAnotherTeachersClass() {
        User zhang = user("t_zhang");
        TeachingClass victim = teachingClassRepository.findAll().stream()
                .filter(tc -> !tc.getTeacher().getId().equals(zhang.getId()))
                .findFirst()
                .orElseThrow();
        Long victimId = victim.getId();
        Long courseId = victim.getCourse().getId();
        Long clazzId = victim.getClazz() == null ? null : victim.getClazz().getId();
        String name = victim.getName();

        UserContext.set(zhang);
        Map<String, Object> body = new HashMap<>();
        body.put("courseId", courseId);
        body.put("teacherId", zhang.getId());
        body.put("clazzId", clazzId);
        body.put("name", name);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> teachingClassService.save(victimId, body),
                "教师不应能修改他人任教的教学班");
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("更新教学班时未传 finished 字段不应把已结课状态重置为 false")
    void updateKeepsFinishedFlagWhenFieldAbsent() {
        UserContext.set(user("admin"));
        TeachingClass tc = teachingClassRepository.findAll().get(0);
        tc.setFinished(true);
        teachingClassRepository.saveAndFlush(tc);

        Map<String, Object> body = new HashMap<>();
        body.put("courseId", tc.getCourse().getId());
        body.put("teacherId", tc.getTeacher().getId());
        body.put("clazzId", tc.getClazz() == null ? null : tc.getClazz().getId());
        body.put("name", tc.getName());

        teachingClassService.save(tc.getId(), body);

        assertTrue(teachingClassRepository.findById(tc.getId()).orElseThrow().getFinished(),
                "未提交 finished 字段时不应改动结课状态");
    }

    @Test
    @DisplayName("删除教学班应一并清理已退选的选课记录，不应触发外键错误")
    void deleteTeachingClassRemovesDroppedEnrollments() {
        UserContext.set(user("admin"));
        // 造一个没有作业的教学班，并挂一条“已退选”记录
        TeachingClass tc = new TeachingClass();
        tc.setName("AUDIT-待删除教学班");
        tc.setCourse(courseRepository.findAll().get(0));
        tc.setTeacher(user("t_zhang"));
        tc.setSemester("2026-2027-1");
        tc.setFinished(false);
        teachingClassRepository.saveAndFlush(tc);
        Long tcId = tc.getId();

        User student = userRepository.findByRole(Role.STUDENT).get(0);
        Enrollment enrollment = new Enrollment();
        enrollment.setTeachingClass(tc);
        enrollment.setStudent(student);
        enrollment.setStatus(EnrollmentStatus.DROPPED);
        enrollmentRepository.saveAndFlush(enrollment);

        assertDoesNotThrow(() -> {
            teachingClassService.delete(tcId);
            entityManager.flush();
        }, "已退选记录残留会导致外键约束失败");
    }

    @Test
    @DisplayName("管理员修改用户时不应清空未提交的邮箱、电话与班级")
    void updateUserKeepsFieldsThatWereNotSent() {
        UserContext.set(user("admin"));
        User target = user("2023010102");
        Long targetId = target.getId();
        String email = target.getEmail();
        String phone = target.getPhone();
        Long clazzId = target.getClazz() == null ? null : target.getClazz().getId();
        assertNotNull(email, "演示数据中该学生应有邮箱");

        UserService.UserForm form = new UserService.UserForm(
                target.getUsername(), "何雨欣改", null, null, null, null, null, null, null);
        userService.update(targetId, form);

        User after = userRepository.findById(targetId).orElseThrow();
        assertEquals(email, after.getEmail(), "未提交 email 时不应清空邮箱");
        assertEquals(phone, after.getPhone(), "未提交 phone 时不应清空电话");
        if (clazzId != null) {
            assertNotNull(after.getClazz(), "未提交 clazzId 时不应清空班级");
            assertEquals(clazzId, after.getClazz().getId());
        }
        assertEquals("何雨欣改", after.getName());
    }

    @Test
    @DisplayName("把课程编号改成已存在的编号时应给出业务提示而不是数据库约束异常")
    void duplicateCourseCodeOnUpdateIsRejectedAsBusinessError() {
        UserContext.set(user("admin"));
        List<Course> courses = courseRepository.findAll();
        Course first = courses.get(0);
        Course second = courses.get(1);
        Long firstId = first.getId();
        String duplicatedCode = second.getCode();
        String name = first.getName();

        Map<String, Object> body = new HashMap<>();
        body.put("code", duplicatedCode);
        body.put("name", name);

        BusinessException ex = assertThrows(BusinessException.class, () -> {
            courseService.save(firstId, body);
            entityManager.flush();
        }, "重复课程编号应提示业务错误");
        assertTrue(ex.getMessage().contains("课程"), "提示信息应说明是课程编号重复");
    }

    @Test
    @DisplayName("班级 grade 为空时班级列表不应抛空指针")
    void classListToleratesNullGrade() {
        UserContext.set(user("admin"));
        Clazz clazz = clazzRepository.findAll().get(0);
        clazz.setGrade(null);
        clazzRepository.saveAndFlush(clazz);

        assertDoesNotThrow(() -> orgService.clazzes(null), "grade 可空但排序未做空值保护");
    }

    @Test
    @DisplayName("非法参数应返回 400 而不是 500")
    void badRequestIsMappedTo400() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<ApiResponse> illegal = handler.handleOther(
                new IllegalArgumentException("No enum constant com.example.homework.domain.enums.UserStatus.BOGUS"),
                request);
        assertEquals(HttpStatus.BAD_REQUEST, illegal.getStatusCode(), "非法枚举值应返回 400");
        assertNotNull(illegal.getBody());
        assertEquals(400, illegal.getBody().code());

        ResponseEntity<ApiResponse> numberFormat = handler.handleOther(
                new NumberFormatException("For input string: \"null\""), request);
        assertEquals(HttpStatus.BAD_REQUEST, numberFormat.getStatusCode(), "数字格式错误应返回 400");

        ResponseEntity<ApiResponse> missing = handler.handleOther(
                new org.springframework.web.bind.MissingServletRequestParameterException("clazzId", "Long"),
                request);
        assertEquals(HttpStatus.BAD_REQUEST, missing.getStatusCode(), "缺少必填参数应返回 400");
    }

    @Test
    @DisplayName("作业已批阅后学生重新提交不应清空教师录入的分数")
    void resubmitAfterGradingDoesNotEraseScore() {
        User student = user("2023010101");
        Submission graded = submissionRepository.findAll().stream()
                .filter(s -> s.getStudent().getId().equals(student.getId()))
                .filter(s -> s.getScore() != null)
                .findFirst()
                .orElseThrow();
        Long assignmentId = graded.getAssignment().getId();
        Long submissionId = graded.getId();
        Double score = graded.getScore();

        // 保证该作业处于可提交状态且未过期，否则会先被别的校验拦住
        graded.getAssignment().setStatus(AssignmentStatus.PUBLISHED);
        graded.getAssignment().setDeadline(LocalDateTime.now().plusDays(7));
        graded.getAssignment().setAllowLate(true);
        assignmentRepository.saveAndFlush(graded.getAssignment());

        UserContext.set(student);
        assertThrows(BusinessException.class,
                () -> submissionService.submit(assignmentId, "重新提交的作业内容", "java", null),
                "已批阅的提交应拒绝重新提交");

        assertEquals(score, submissionRepository.findById(submissionId).orElseThrow().getScore(),
                "教师已录入的分数不应被重新提交清空");
    }

    @Test
    @DisplayName("学生不应通过 all=true 看到发给其他角色的公告")
    void studentCannotSeeOtherRolesAnnouncements() {
        UserContext.set(user("2023010101"));
        int visible = announcementService.list(false).size();
        int leaked = announcementService.list(true).size();
        assertEquals(visible, leaked, "all 参数不应绕过角色可见性过滤");
    }

    @Test
    @DisplayName("提交作业缺少 assignmentId 时应返回 400 业务错误")
    void submitWithoutAssignmentIdIsBusinessError() {
        UserContext.set(user("2023010101"));
        Map<String, Object> body = new HashMap<>();
        body.put("content", "只有内容的提交");

        BusinessException ex = assertThrows(BusinessException.class, () -> submissionController.submit(body));
        assertEquals(400, ex.getCode());
    }

    @Test
    @DisplayName("学生不应查看自己未选修的教学班名单")
    void studentCannotReadUnenrolledTeachingClassRoster() {
        User student = user("2023010101");
        UserContext.set(student);
        TeachingClass other = teachingClassRepository.findAll().stream()
                .filter(tc -> enrollmentRepository
                        .findByTeachingClassIdAndStudentId(tc.getId(), student.getId()).isEmpty())
                .findFirst()
                .orElseThrow();
        Long otherId = other.getId();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> teachingClassService.detail(otherId));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("作业满分必须大于 0，否则后续百分比计算会出现 NaN/Infinity")
    void assignmentWithZeroTotalScoreIsRejected() {
        User zhang = user("t_zhang");
        TeachingClass own = teachingClassRepository.findByTeacherId(zhang.getId()).get(0);
        Long teachingClassId = own.getId();
        UserContext.set(zhang);

        Map<String, Object> body = new HashMap<>();
        body.put("teachingClassId", teachingClassId);
        body.put("title", "AUDIT-零分作业");
        body.put("type", "CODING");
        body.put("totalScore", 0);
        body.put("deadline", LocalDateTime.now().plusDays(3).toString().replace('T', ' '));

        assertThrows(BusinessException.class, () -> assignmentService.save(null, body),
                "满分为 0 的作业会导致 0/0，应被拒绝");
    }

    @Test
    @DisplayName("成绩单遇到满分为 0 的历史作业时不应算出 NaN/Infinity")
    void transcriptStaysFiniteForZeroTotalScoreAssignment() {
        User student = user("2023010101");
        UserContext.set(student);
        TeachingClass tc = enrollmentRepository
                .findByStudentIdAndStatus(student.getId(), EnrollmentStatus.ENROLLED)
                .get(0).getTeachingClass();

        Assignment legacy = new Assignment();
        legacy.setTeachingClass(tc);
        legacy.setTeacher(tc.getTeacher());
        legacy.setTitle("AUDIT-历史零分作业");
        legacy.setType(AssignmentType.CODING);
        legacy.setStatus(AssignmentStatus.PUBLISHED);
        legacy.setTotalScore(0.0);
        legacy.setDeadline(LocalDateTime.now().plusDays(3));
        legacy.setPublishTime(LocalDateTime.now());
        assignmentRepository.saveAndFlush(legacy);

        Submission s = new Submission();
        s.setAssignment(legacy);
        s.setStudent(student);
        s.setScore(10.0);
        s.setStatus(SubmissionStatus.GRADED);
        s.setSubmitTime(LocalDateTime.now());
        submissionRepository.saveAndFlush(s);

        List<Map<String, Object>> transcript = statsService.studentTranscript();
        for (Map<String, Object> row : transcript) {
            Object average = row.get("average");
            assertNotNull(average);
            double value = ((Number) average).doubleValue();
            assertTrue(Double.isFinite(value), "成绩单平均分必须为有限值，实际为 " + value);
            // 百分制平均分不可能超过 100；Infinity 经 Math.round 会变成 9.22E17，这里直接兜住
            assertTrue(value >= 0 && value <= 100.5,
                    "成绩单平均分应为 0~100 的百分制，实际为 " + value);
        }
    }

    @Test
    @DisplayName("公告列表的 canEdit：教师仅本人公告为 true，管理员全部为 true")
    void announcementListCanEditMatchesManagePermission() {
        User zhang = user("t_zhang");
        UserContext.set(zhang);
        List<Map<String, Object>> teacherList = announcementService.list(false);
        assertTrue(teacherList.stream().anyMatch(a -> String.valueOf(zhang.getId()).equals(String.valueOf(a.get("publisherId")))),
                "测试数据中应有张明本人发布的公告");
        assertTrue(teacherList.stream().anyMatch(a -> !String.valueOf(zhang.getId()).equals(String.valueOf(a.get("publisherId")))),
                "测试数据中应有他人发布的公告，才能验证按钮被隐藏");
        for (Map<String, Object> a : teacherList) {
            boolean own = String.valueOf(zhang.getId()).equals(String.valueOf(a.get("publisherId")));
            assertEquals(own, a.get("canEdit"), "教师仅本人发布的公告应可编辑");
        }

        UserContext.set(user("admin"));
        List<Map<String, Object>> adminList = announcementService.list(true);
        assertTrue(adminList.stream().anyMatch(a -> !String.valueOf(user("admin").getId()).equals(String.valueOf(a.get("publisherId")))),
                "管理员应能看到他人发布的公告");
        assertTrue(adminList.stream().allMatch(a -> Boolean.TRUE.equals(a.get("canEdit"))),
                "管理员应可管理全部公告");
    }

    @Test
    @DisplayName("教师不得编辑、删除他人公告，管理员可以管理他人公告")
    void teacherCannotModifyOthersAnnouncementButAdminCan() {
        User zhang = user("t_zhang");
        UserContext.set(zhang);
        List<Map<String, Object>> teacherList = announcementService.list(false);
        Map<String, Object> other = teacherList.stream()
                .filter(a -> !String.valueOf(zhang.getId()).equals(String.valueOf(a.get("publisherId"))))
                .findFirst().orElseThrow();
        Long otherId = ((Number) other.get("id")).longValue();
        Map<String, Object> body = new HashMap<>();
        body.put("title", other.get("title"));
        body.put("content", other.get("content"));
        body.put("targetRole", other.get("targetRole"));
        body.put("pinned", other.get("pinned"));

        BusinessException update = assertThrows(BusinessException.class,
                () -> announcementService.save(otherId, body));
        assertEquals(403, update.getCode());
        BusinessException delete = assertThrows(BusinessException.class,
                () -> announcementService.delete(otherId));
        assertEquals(403, delete.getCode());
        assertTrue(announcementService.list(false).stream()
                        .anyMatch(a -> otherId.equals(((Number) a.get("id")).longValue())),
                "被拒绝的删除不应真的删掉公告");

        UserContext.set(user("admin"));
        assertDoesNotThrow(() -> announcementService.delete(otherId));
        assertTrue(announcementService.list(true).stream()
                .noneMatch(a -> otherId.equals(((Number) a.get("id")).longValue())),
                "管理员应能删除他人公告");
    }
}
