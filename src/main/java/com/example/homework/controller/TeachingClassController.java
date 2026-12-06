package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.TeachingClassService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.STUDENT;
import static com.example.homework.domain.enums.Role.TEACHER;

@RestController
@RequestMapping("/api/teaching-classes")
public class TeachingClassController {

    private final TeachingClassService teachingClassService;

    public TeachingClassController(TeachingClassService teachingClassService) {
        this.teachingClassService = teachingClassService;
    }

    @GetMapping
    public ApiResponse list(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String semester) {
        return ApiResponse.ok(teachingClassService.visible(keyword, semester));
    }

    @GetMapping("/{id}")
    public ApiResponse detail(@PathVariable Long id) {
        return ApiResponse.ok(teachingClassService.detail(id));
    }

    @PostMapping
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(teachingClassService.save(null, body));
    }

    @PutMapping("/{id}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(teachingClassService.save(id, body));
    }

    @DeleteMapping("/{id}")
    @RequireRole(ADMIN)
    public ApiResponse delete(@PathVariable Long id) {
        teachingClassService.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/optional")
    @RequireRole(STUDENT)
    public ApiResponse optional() {
        return ApiResponse.ok(teachingClassService.optionalCourses());
    }

    @PostMapping("/{id}/enroll")
    @RequireRole(STUDENT)
    public ApiResponse enroll(@PathVariable Long id) {
        teachingClassService.enroll(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/drop")
    @RequireRole(STUDENT)
    public ApiResponse drop(@PathVariable Long id) {
        teachingClassService.drop(id);
        return ApiResponse.ok();
    }
}
