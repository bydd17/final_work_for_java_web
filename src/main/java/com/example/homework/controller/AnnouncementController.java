package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.AnnouncementService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.TEACHER;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public ApiResponse list(@RequestParam(defaultValue = "false") boolean all) {
        return ApiResponse.ok(announcementService.list(all));
    }

    @PostMapping
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(announcementService.save(null, body));
    }

    @PutMapping("/{id}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(announcementService.save(id, body));
    }

    @DeleteMapping("/{id}")
    @RequireRole({ADMIN, TEACHER})
    public ApiResponse delete(@PathVariable Long id) {
        announcementService.delete(id);
        return ApiResponse.ok();
    }
}
