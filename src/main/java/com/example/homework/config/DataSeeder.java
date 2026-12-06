package com.example.homework.config;

import com.example.homework.domain.*;
import com.example.homework.domain.enums.*;
import com.example.homework.repository.*;
import com.example.homework.security.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 演示数据初始化：覆盖管理员 / 教师 / 学生三种角色，5 个专业、10 个班级、
 * 13 门课程、26 个教学班、100+ 次作业与近千条提交批阅记录。
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final MajorRepository majorRepository;
    private final ClazzRepository clazzRepository;
    private final CourseRepository courseRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final AnnouncementRepository announcementRepository;
    private final DiscussionRepository discussionRepository;
    private final NotificationRepository notificationRepository;

    private final Random random = new Random(20261205);
    private final LocalDateTime now = LocalDateTime.now();
    private String semester;

    public DataSeeder(UserRepository userRepository, MajorRepository majorRepository, ClazzRepository clazzRepository,
                      CourseRepository courseRepository, TeachingClassRepository teachingClassRepository,
                      EnrollmentRepository enrollmentRepository, AssignmentRepository assignmentRepository,
                      SubmissionRepository submissionRepository, AnnouncementRepository announcementRepository,
                      DiscussionRepository discussionRepository, NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.majorRepository = majorRepository;
        this.clazzRepository = clazzRepository;
        this.courseRepository = courseRepository;
        this.teachingClassRepository = teachingClassRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.announcementRepository = announcementRepository;
        this.discussionRepository = discussionRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("演示数据已存在，跳过初始化");
            return;
        }
        log.info("开始初始化演示数据……");
        semester = now.getMonthValue() >= 8
                ? now.getYear() + "-" + (now.getYear() + 1) + "-1"
                : (now.getYear() - 1) + "-" + now.getYear() + "-2";

        List<Major> majors = seedMajors();
        List<User> admins = seedAdmins();
        Map<String, User> teachers = seedTeachers();
        List<Clazz> classes = seedClasses(majors);
        List<User> students = seedStudents(classes, majors);
        List<Course> courses = seedCourses(majors);
        List<TeachingClass> teachingClasses = seedTeachingClasses(courses, classes, teachers);
        seedEnrollments(teachingClasses, students);
        List<Assignment> assignments = seedAssignments(teachingClasses);
        seedSubmissions(assignments);
        seedDiscussions(assignments, teachers);
        seedAnnouncements(admins, teachers);
        seedNotifications(assignments, students);

        log.info("演示数据初始化完成：学生 {} 人、教师 {} 人、班级 {} 个、课程 {} 门、教学班 {} 个、作业 {} 次、提交 {} 条",
                userRepository.countByRole(Role.STUDENT), userRepository.countByRole(Role.TEACHER),
                clazzRepository.count(), courseRepository.count(), teachingClassRepository.count(),
                assignmentRepository.count(), submissionRepository.count());
    }

    private List<Major> seedMajors() {
        List<Major> majors = new ArrayList<>();
        for (String[] row : SeedContent.MAJORS) {
            Major major = new Major();
            major.setCode(row[0]);
            major.setName(row[1]);
            major.setCollege("计算机与信息工程学院");
            major.setDescription(row[1] + "专业人才培养方案");
            majors.add(major);
        }
        return majorRepository.saveAll(majors);
    }

    private List<User> seedAdmins() {
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(TokenService.hashPassword("123456"));
        admin.setName("系统管理员");
        admin.setRole(Role.ADMIN);
        admin.setEmail("admin@cs.edu.cn");
        admin.setPhone("13800000000");
        admin.setStudentNo("A0001");

        User dean = new User();
        dean.setUsername("jwc");
        dean.setPassword(TokenService.hashPassword("123456"));
        dean.setName("教务秘书");
        dean.setRole(Role.ADMIN);
        dean.setEmail("jwc@cs.edu.cn");
        dean.setPhone("13800000001");
        dean.setStudentNo("A0002");
        return userRepository.saveAll(List.of(admin, dean));
    }

    private Map<String, User> seedTeachers() {
        Map<String, User> map = new LinkedHashMap<>();
        int index = 1;
        for (String[] row : SeedContent.TEACHERS) {
            User teacher = new User();
            teacher.setUsername(row[0]);
            teacher.setPassword(TokenService.hashPassword("123456"));
            teacher.setName(row[1]);
            teacher.setRole(Role.TEACHER);
            teacher.setTitle(row[2]);
            teacher.setStudentNo("T" + String.format("%04d", index++));
            teacher.setEmail(row[0] + "@cs.edu.cn");
            teacher.setPhone("139" + String.format("%08d", 10000000 + random.nextInt(89999999)));
            map.put(row[0], userRepository.save(teacher));
        }
        return map;
    }

    private List<Clazz> seedClasses(List<Major> majors) {
        List<Clazz> classes = new ArrayList<>();
        int[] grades = {now.getYear() - 3, now.getYear() - 2};
        for (Major major : majors) {
            for (int grade : grades) {
                Clazz clazz = new Clazz();
                clazz.setName(major.getName() + (grade % 100) + "01班");
                clazz.setGrade(grade);
                clazz.setMajor(major);
                clazz.setAdvisor(SeedContent.TEACHERS[random.nextInt(SeedContent.TEACHERS.length)][1]);
                classes.add(clazz);
            }
        }
        return clazzRepository.saveAll(classes);
    }

    private List<User> seedStudents(List<Clazz> classes, List<Major> majors) {
        List<User> students = new ArrayList<>();
        for (int ci = 0; ci < classes.size(); ci++) {
            Clazz clazz = classes.get(ci);
            int majorIndex = majors.indexOf(clazz.getMajor()) + 1;
            for (int i = 1; i <= 12; i++) {
                String number = clazz.getGrade() + String.format("%02d", majorIndex)
                        + String.format("%02d", (ci % 2) + 1) + String.format("%02d", i);
                User student = new User();
                student.setUsername(number);
                student.setPassword(TokenService.hashPassword("123456"));
                student.setName(SeedContent.SURNAMES[random.nextInt(SeedContent.SURNAMES.length)]
                        + SeedContent.GIVEN[random.nextInt(SeedContent.GIVEN.length)]);
                student.setRole(Role.STUDENT);
                student.setStudentNo(number);
                student.setClazz(clazz);
                student.setEmail(number + "@stu.cs.edu.cn");
                student.setPhone("137" + String.format("%08d", 10000000 + random.nextInt(89999999)));
                students.add(student);
            }
        }
        return userRepository.saveAll(students);
    }

    private List<Course> seedCourses(List<Major> majors) {
        Map<String, Major> majorMap = new HashMap<>();
        majors.forEach(m -> majorMap.put(m.getCode(), m));
        String[] colors = {"#4f7cf5", "#12b886", "#f59f00", "#e8590c", "#7048e8", "#0c8599"};
        List<Course> courses = new ArrayList<>();
        int i = 0;
        for (String[] row : SeedContent.COURSES) {
            Course course = new Course();
            course.setCode(row[0]);
            course.setName(row[1]);
            course.setCredit(Double.valueOf(row[2]));
            course.setMajor(majorMap.get(row[3]));
            course.setSemester(semester);
            course.setDescription(row[5]);
            course.setColor(colors[i++ % colors.length]);
            courses.add(course);
        }
        return courseRepository.saveAll(courses);
    }

    private List<TeachingClass> seedTeachingClasses(List<Course> courses, List<Clazz> classes,
                                                    Map<String, User> teachers) {
        List<TeachingClass> list = new ArrayList<>();
        String[] schedules = {"周一 1-2节", "周一 3-4节", "周二 3-4节", "周三 5-6节", "周四 1-2节", "周五 3-4节"};
        String[] rooms = {"教一楼 A201", "教一楼 A305", "实验楼 B102", "实验楼 B407", "教二楼 C301", "教二楼 C102"};
        for (int i = 0; i < SeedContent.COURSES.length; i++) {
            Course course = courses.get(i);
            User teacher = teachers.get(SeedContent.COURSES[i][4]);
            for (Clazz clazz : classes) {
                if (!clazz.getMajor().getId().equals(course.getMajor().getId())) {
                    continue;
                }
                TeachingClass tc = new TeachingClass();
                tc.setCourse(course);
                tc.setTeacher(teacher);
                tc.setClazz(clazz);
                tc.setSemester(semester);
                tc.setName(course.getName() + "(" + clazz.getName().replace("班", "") + ")");
                tc.setSchedule(schedules[(i + clazz.getGrade()) % schedules.length]);
                tc.setClassroom(rooms[(i + clazz.getGrade()) % rooms.length]);
                tc.setFinished(false);
                list.add(tc);
            }
        }
        return teachingClassRepository.saveAll(list);
    }

    private void seedEnrollments(List<TeachingClass> teachingClasses, List<User> students) {
        List<Enrollment> enrollments = new ArrayList<>();
        for (TeachingClass tc : teachingClasses) {
            for (User student : students) {
                if (student.getClazz() != null && tc.getClazz() != null
                        && student.getClazz().getId().equals(tc.getClazz().getId())) {
                    Enrollment e = new Enrollment();
                    e.setTeachingClass(tc);
                    e.setStudent(student);
                    e.setStatus(EnrollmentStatus.ENROLLED);
                    e.setCreatedAt(now.minusDays(45).plusHours(random.nextInt(72)));
                    enrollments.add(e);
                }
            }
        }
        enrollmentRepository.saveAll(enrollments);
    }

    private List<Assignment> seedAssignments(List<TeachingClass> teachingClasses) {
        List<Assignment> assignments = new ArrayList<>();
        int tcIndex = 0;
        for (TeachingClass tc : teachingClasses) {
            int count = 3 + (tcIndex % 2);
            for (int i = 0; i < count; i++) {
                String[] template = SeedContent.ASSIGNMENT_TEMPLATES[
                        (tcIndex + i) % SeedContent.ASSIGNMENT_TEMPLATES.length];
                Assignment a = new Assignment();
                a.setTeachingClass(tc);
                a.setTeacher(tc.getTeacher());
                a.setTitle(tc.getCourse().getName() + " · " + template[0]);
                a.setType(AssignmentType.valueOf(template[1]));
                a.setTotalScore(100.0);
                a.setAllowLate(i != 3);
                a.setDescription("本次作业对应《" + tc.getCourse().getName() + "》第 " + (i + 1)
                        + " 个教学单元，请结合课堂讲授内容独立完成，并在截止时间前提交。");
                a.setRequirement("""
                        1. 提交内容须包含完整实现或实验记录；
                        2. 编程题请标注所使用语言与运行环境；
                        3. 需附简要的设计思路与复杂度分析；
                        4. 严禁抄袭，系统会自动进行相似度检测。""");
                if (i == 0) {
                    a.setPublishTime(now.minusDays(30));
                    a.setDeadline(now.minusDays(18));
                    a.setStatus(AssignmentStatus.CLOSED);
                } else if (i == 1) {
                    a.setPublishTime(now.minusDays(16));
                    a.setDeadline(now.minusDays(5));
                    a.setStatus(AssignmentStatus.CLOSED);
                } else if (i == 2) {
                    a.setPublishTime(now.minusDays(6));
                    a.setDeadline(now.plusDays(2 + random.nextInt(6)));
                    a.setStatus(AssignmentStatus.PUBLISHED);
                } else {
                    a.setPublishTime(now.minusDays(1));
                    a.setDeadline(now.plusDays(10 + random.nextInt(5)));
                    a.setStatus(tcIndex % 7 == 0 ? AssignmentStatus.DRAFT : AssignmentStatus.PUBLISHED);
                }
                a.setCreatedAt(a.getPublishTime());
                assignments.add(a);
            }
            tcIndex++;
        }
        return assignmentRepository.saveAll(assignments);
    }

    private void seedSubmissions(List<Assignment> assignments) {
        List<Submission> batch = new ArrayList<>();
        for (Assignment assignment : assignments) {
            if (assignment.getStatus() == AssignmentStatus.DRAFT) {
                continue;
            }
            List<Enrollment> enrollments = enrollmentRepository.findByTeachingClassIdAndStatus(
                    assignment.getTeachingClass().getId(), EnrollmentStatus.ENROLLED);
            for (Enrollment enrollment : enrollments) {
                if (random.nextDouble() > 0.88) {
                    continue;
                }
                User student = enrollment.getStudent();
                Submission s = new Submission();
                s.setAssignment(assignment);
                s.setStudent(student);
                boolean coding = assignment.getType() == AssignmentType.CODING
                        || assignment.getType() == AssignmentType.PROJECT;
                boolean useJava = random.nextBoolean();
                s.setCodeLanguage(coding ? (useJava ? "java" : "python") : "markdown");
                s.setContent(coding
                        ? SeedContent.codeSample(student.getName(), assignment.getTitle(), useJava, random)
                        : SeedContent.reportSample(student.getName(), assignment.getTitle()));
                s.setFileName(student.getStudentNo() + (coding ? "_solution." + (useJava ? "java" : "py") : "_report.md"));

                boolean late = random.nextDouble() < 0.15;
                LocalDateTime submitTime = late
                        ? assignment.getDeadline().plusHours(2 + random.nextInt(40))
                        : assignment.getDeadline().minusHours(2 + random.nextInt(60));
                if (submitTime.isAfter(now)) {
                    submitTime = now.minusHours(1 + random.nextInt(20));
                }
                s.setSubmitTime(submitTime);
                s.setLate(late);
                s.setSubmitCount(1 + random.nextInt(2));
                s.setSimilarity(Math.round(random.nextDouble() * 35 * 10) / 10.0);

                boolean graded = random.nextDouble() < 0.85
                        && assignment.getStatus() == AssignmentStatus.CLOSED;
                if (graded) {
                    int base = 62 + random.nextInt(38);
                    if (late) {
                        base = Math.max(50, base - 5);
                    }
                    s.setScore((double) base);
                    s.setStatus(SubmissionStatus.GRADED);
                    s.setComment(SeedContent.COMMENTS[random.nextInt(SeedContent.COMMENTS.length)]);
                    s.setGradedTime(submitTime.plusDays(1 + random.nextInt(4)));
                    s.setGrader(assignment.getTeacher());
                } else {
                    s.setStatus(random.nextDouble() < 0.05
                            ? SubmissionStatus.RETURNED : SubmissionStatus.SUBMITTED);
                    if (s.getStatus() == SubmissionStatus.RETURNED) {
                        s.setComment("提交内容不完整，请补充设计说明后重新提交。");
                    }
                }
                batch.add(s);
            }
        }
        submissionRepository.saveAll(batch);
    }

    private void seedDiscussions(List<Assignment> assignments, Map<String, User> teachers) {
        String[][] questions = {
                {"老师，这道题的时间复杂度要求是 O(n log n) 吗？我用归并排序是否可以？", "可以的，归并排序稳定且复杂度符合要求，注意补充空间复杂度分析。"},
                {"实验报告里的对比数据需要几组测试用例？", "建议至少覆盖小、中、大三种规模，每组重复三次取平均。"},
                {"接口设计的部分我不太确定如何拆分模块，能否给个示例？", "可以先按控制器、服务、仓储三层拆分，我在课上演示的示例代码可直接参考。"},
                {"提交后发现有一处边界条件写错了，可以重新提交吗？", "截止前可以随时覆盖提交，系统会保留最后一次的内容。"}
        };
        List<Discussion> list = new ArrayList<>();
        List<Assignment> candidates = assignments.stream()
                .filter(a -> a.getStatus() != AssignmentStatus.DRAFT)
                .limit(10)
                .toList();
        for (Assignment assignment : candidates) {
            List<Enrollment> enrollments = enrollmentRepository.findByTeachingClassIdAndStatus(
                    assignment.getTeachingClass().getId(), EnrollmentStatus.ENROLLED);
            if (enrollments.isEmpty()) {
                continue;
            }
            int askCount = 1 + random.nextInt(2);
            for (int i = 0; i < askCount; i++) {
                User student = enrollments.get(random.nextInt(enrollments.size())).getStudent();
                String[] pair = questions[random.nextInt(questions.length)];
                Discussion question = new Discussion();
                question.setAssignment(assignment);
                question.setUser(student);
                question.setContent(pair[0]);
                question.setCreatedAt(assignment.getPublishTime().plusDays(1 + random.nextInt(3)));
                list.add(question);
            }
        }
        List<Discussion> saved = discussionRepository.saveAll(list);
        List<Discussion> replies = new ArrayList<>();
        for (Discussion question : saved) {
            if (random.nextDouble() < 0.8) {
                Discussion reply = new Discussion();
                reply.setAssignment(question.getAssignment());
                reply.setUser(question.getAssignment().getTeacher());
                reply.setContent(questions[random.nextInt(questions.length)][1]);
                reply.setParentId(question.getId());
                reply.setCreatedAt(question.getCreatedAt().plusHours(2 + random.nextInt(20)));
                replies.add(reply);
            }
        }
        discussionRepository.saveAll(replies);
    }

    private void seedAnnouncements(List<User> admins, Map<String, User> teachers) {
        List<Announcement> list = new ArrayList<>();
        String[][] data = {
                {"关于本学期在线作业系统正式启用的通知", "各位师生：本学期起所有课程作业统一在本系统发布与提交，请及时修改初始密码并完善个人信息。", null, "true"},
                {"期中教学检查安排", "第 9-10 周开展期中教学检查，各教学班需完成不少于 3 次作业布置与批阅，请任课教师提前准备。", null, "true"},
                {"作业提交规范提醒", "提交前请确认文件命名规范为「学号_姓名_作业编号」，代码题请附运行环境说明。", "STUDENT", "false"},
                {"关于禁止抄袭的说明", "系统将对全部提交进行相似度检测，相似度超过 40% 的作业按零分处理并记入诚信档案。", "STUDENT", "false"},
                {"教师端批阅流程更新", "作业截止后请在 5 个工作日内完成批阅，可通过「批阅中心」进行批量评分与退回修改。", "TEACHER", "false"},
                {"实验楼 B 区机房网络维护通知", "本周六 08:00-12:00 实验楼 B 区机房进行网络设备升级，期间在线编程实验可能受影响。", null, "false"}
        };
        int i = 0;
        for (String[] row : data) {
            Announcement a = new Announcement();
            a.setTitle(row[0]);
            a.setContent(row[1]);
            a.setTargetRole(row[2] == null ? null : Role.valueOf(row[2]));
            a.setPinned(Boolean.parseBoolean(row[3]));
            a.setPublisher(i % 2 == 0 ? admins.get(0) : admins.get(1));
            a.setCreatedAt(now.minusDays(20 - i * 3L));
            list.add(a);
            i++;
        }
        Announcement teacherNotice = new Announcement();
        teacherNotice.setTitle("数据结构课程组教研活动安排");
        teacherNotice.setContent("本周四下午 15:00 在实验楼 B407 开展课程组教研活动，讨论期末命题与作业评分标准。");
        teacherNotice.setPublisher(teachers.get("t_zhang"));
        teacherNotice.setPinned(false);
        teacherNotice.setCreatedAt(now.minusDays(4));
        list.add(teacherNotice);
        announcementRepository.saveAll(list);
    }

    private void seedNotifications(List<Assignment> assignments, List<User> students) {
        List<Notification> list = new ArrayList<>();
        List<Assignment> published = assignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PUBLISHED)
                .limit(12)
                .toList();
        for (Assignment a : published) {
            List<Enrollment> enrollments = enrollmentRepository.findByTeachingClassIdAndStatus(
                    a.getTeachingClass().getId(), EnrollmentStatus.ENROLLED);
            for (Enrollment e : enrollments.subList(0, Math.min(4, enrollments.size()))) {
                Notification n = new Notification();
                n.setUser(e.getStudent());
                n.setTitle("新作业发布");
                n.setContent(a.getTeachingClass().getCourse().getName() + " 发布了作业「" + a.getTitle() + "」");
                n.setType("ASSIGNMENT");
                n.setLink("/assignments/" + a.getId());
                n.setReadFlag(random.nextBoolean());
                n.setCreatedAt(a.getPublishTime());
                list.add(n);
            }
        }
        for (User teacher : userRepository.findByRole(Role.TEACHER)) {
            Notification n = new Notification();
            n.setUser(teacher);
            n.setTitle("待批阅提醒");
            n.setContent("您有新的学生作业提交待批阅，请及时处理。");
            n.setType("GRADE");
            n.setLink("/grading");
            n.setReadFlag(false);
            n.setCreatedAt(now.minusHours(6));
            list.add(n);
        }
        notificationRepository.saveAll(list);
    }
}
