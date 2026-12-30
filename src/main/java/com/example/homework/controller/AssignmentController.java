package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.AssignmentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.STUDENT;
import static com.example.homework.domain.enums.Role.TEACHER;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public ApiResponse list(@RequestParam(required = false) Long teachingClassId,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String type) {
        return ApiResponse.ok(assignmentService.list(teachingClassId, keyword, status, type));
    }

    @GetMapping("/{id}")
    public ApiResponse detail(@PathVariable Long id) {
        return ApiResponse.ok(assignmentService.detail(id));
    }

    @PostMapping
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(assignmentService.save(null, body));
    }

    @PutMapping("/{id}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(assignmentService.save(id, body));
    }

    @DeleteMapping("/{id}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse delete(@PathVariable Long id) {
        assignmentService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/publish")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse publish(@PathVariable Long id) {
        assignmentService.publish(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/close")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse close(@PathVariable Long id) {
        assignmentService.close(id);
        return ApiResponse.ok();
    }

    @GetMapping("/todo")
    @RequireRole(STUDENT)
    public ApiResponse todo() {
        return ApiResponse.ok(assignmentService.todo());
    }

    @PostMapping("/{id}/run")
    public ApiResponse runCode(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        String language = (String) body.get("language");
        String stdin = (String) body.get("stdin");
        boolean useSamples = Boolean.parseBoolean(String.valueOf(body.getOrDefault("useSamples", false)));
        return ApiResponse.ok(assignmentService.runCode(id, code, language, stdin, useSamples));
    }

    @PostMapping("/{id}/regrade")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse regrade(@PathVariable Long id) {
        return ApiResponse.ok(assignmentService.regradeAll(id));
    }

    @PostMapping("/{id}/remind-all")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse remindAll(@PathVariable Long id) {
        return ApiResponse.ok(assignmentService.remindNotSubmitted(id));
    }
}
