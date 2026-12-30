package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.SubmissionService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.STUDENT;
import static com.example.homework.domain.enums.Role.TEACHER;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping
    @RequireRole(STUDENT)
    public ApiResponse submit(@RequestBody Map<String, Object> body) {
        Long assignmentId = com.example.homework.common.DtoSupport.requireId(body, "assignmentId");
        return ApiResponse.ok(submissionService.submit(
                assignmentId,
                (String) body.get("content"),
                (String) body.get("codeLanguage"),
                (String) body.get("fileName"),
                (String) body.get("filePath")));
    }

    @GetMapping("/mine")
    @RequireRole(STUDENT)
    public ApiResponse mine() {
        return ApiResponse.ok(submissionService.mySubmissions());
    }

    @GetMapping("/assignment/{assignmentId}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse byAssignment(@PathVariable Long assignmentId) {
        return ApiResponse.ok(submissionService.listByAssignment(assignmentId));
    }

    @GetMapping("/{id}")
    public ApiResponse detail(@PathVariable Long id) {
        return ApiResponse.ok(submissionService.detail(id));
    }

    @GetMapping("/{id}/compare")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse compare(@PathVariable Long id) {
        return ApiResponse.ok(submissionService.compare(id));
    }

    @PostMapping("/{id}/grade")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse grade(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object score = body.get("score");
        submissionService.grade(id,
                score == null ? null : Double.valueOf(String.valueOf(score)),
                (String) body.get("comment"),
                (String) body.get("status"));
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/return")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse returnBack(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        submissionService.returnForRevision(id, (String) body.get("comment"));
        return ApiResponse.ok();
    }
}
