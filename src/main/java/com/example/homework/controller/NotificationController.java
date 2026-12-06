package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.service.NotificationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse list() {
        return ApiResponse.ok(notificationService.list());
    }

    @GetMapping("/unread-count")
    public ApiResponse unread() {
        return ApiResponse.ok(notificationService.unreadCount());
    }

    @PostMapping("/read-all")
    public ApiResponse readAll() {
        notificationService.markAllRead();
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/read")
    public ApiResponse read(@PathVariable Long id) {
        notificationService.markRead(id);
        return ApiResponse.ok();
    }
}
