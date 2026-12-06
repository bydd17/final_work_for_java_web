package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.common.DtoSupport;
import com.example.homework.repository.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final MajorRepository majorRepository;
    private final ClazzRepository clazzRepository;
    private final AssignmentRepository assignmentRepository;

    public PublicController(UserRepository userRepository, CourseRepository courseRepository,
                            MajorRepository majorRepository, ClazzRepository clazzRepository,
                            AssignmentRepository assignmentRepository) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.majorRepository = majorRepository;
        this.clazzRepository = clazzRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @GetMapping("/meta")
    public ApiResponse meta() {
        List<Map<String, Object>> demoAccounts = List.of(
                DtoSupport.map("role", "管理员", "username", "admin", "password", "123456",
                        "desc", "教务管理：用户、专业、班级、课程与全局数据"),
                DtoSupport.map("role", "教师", "username", "t_zhang", "password", "123456",
                        "desc", "张明教授：发布作业、批阅、成绩分析"),
                DtoSupport.map("role", "学生", "username", "2023010101", "password", "123456",
                        "desc", "计算机科学与技术 2023 级学生")
        );
        return ApiResponse.ok(Map.of(
                "systemName", "计算机学科在线作业系统",
                "demoAccounts", demoAccounts,
                "stats", Map.of(
                        "studentCount", userRepository.countByRole(com.example.homework.domain.enums.Role.STUDENT),
                        "courseCount", courseRepository.count(),
                        "majorCount", majorRepository.count(),
                        "classCount", clazzRepository.count(),
                        "assignmentCount", assignmentRepository.count())));
    }

    @GetMapping("/health")
    public ApiResponse health() {
        return ApiResponse.ok(Map.of("status", "UP"));
    }
}
