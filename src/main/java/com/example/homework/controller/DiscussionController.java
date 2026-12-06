package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.service.DiscussionService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/discussions")
public class DiscussionController {

    private final DiscussionService discussionService;

    public DiscussionController(DiscussionService discussionService) {
        this.discussionService = discussionService;
    }

    @GetMapping("/assignment/{assignmentId}")
    public ApiResponse list(@PathVariable Long assignmentId) {
        return ApiResponse.ok(discussionService.list(assignmentId));
    }

    @PostMapping
    public ApiResponse post(@RequestBody Map<String, Object> body) {
        Long assignmentId = com.example.homework.common.DtoSupport.requireId(body, "assignmentId");
        discussionService.post(assignmentId, (String) body.get("content"),
                com.example.homework.common.DtoSupport.optionalId(body, "parentId"));
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse delete(@PathVariable Long id) {
        discussionService.delete(id);
        return ApiResponse.ok();
    }
}
