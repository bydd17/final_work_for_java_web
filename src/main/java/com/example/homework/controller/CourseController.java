package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.CourseService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.TEACHER;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public ApiResponse list(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Long majorId) {
        return ApiResponse.ok(courseService.list(keyword, majorId));
    }

    @PostMapping
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(courseService.save(null, body));
    }

    @PutMapping("/{id}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(courseService.save(id, body));
    }

    @DeleteMapping("/{id}")
    @RequireRole(ADMIN)
    public ApiResponse delete(@PathVariable Long id) {
        courseService.delete(id);
        return ApiResponse.ok();
    }
}
