package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.STUDENT;
import static com.example.homework.domain.enums.Role.TEACHER;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @RequireRole(ADMIN)
    public ApiResponse list(@RequestParam(required = false) String role,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Long clazzId,
                            @RequestParam(required = false) String status,
                            @RequestParam(defaultValue = "1") int page,
                            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(userService.list(role, keyword, clazzId, status, page, size));
    }

    @GetMapping("/teachers")
    @RequireRole(ADMIN)
    public ApiResponse teachers() {
        return ApiResponse.ok(userService.teachers());
    }

    @GetMapping("/students")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse students(@RequestParam Long clazzId) {
        return ApiResponse.ok(userService.studentsOfClazz(clazzId));
    }

    @PostMapping
    @RequireRole(ADMIN)
    public ApiResponse create(@RequestBody UserService.UserForm form) {
        return ApiResponse.ok(userService.create(form));
    }

    @PutMapping("/{id}")
    @RequireRole(ADMIN)
    public ApiResponse update(@PathVariable Long id, @RequestBody UserService.UserForm form) {
        return ApiResponse.ok(userService.update(id, form));
    }

    @PatchMapping("/{id}/status")
    @RequireRole(ADMIN)
    public ApiResponse updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        userService.updateStatus(id, body.getOrDefault("status", "ACTIVE"));
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/reset-password")
    @RequireRole(ADMIN)
    public ApiResponse resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return ApiResponse.ok(Map.of("defaultPassword", "123456"));
    }

    @PostMapping("/password")
    public ApiResponse changePassword(@RequestBody Map<String, String> body) {
        userService.changePassword(body.get("oldPassword"), body.get("newPassword"));
        return ApiResponse.ok();
    }

    @GetMapping("/profile")
    public ApiResponse profile() {
        return ApiResponse.ok(userService.profile(com.example.homework.security.UserContext.currentUserId()));
    }
}
