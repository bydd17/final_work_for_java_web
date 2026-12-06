package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.example.homework.domain.enums.Role.STUDENT;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public ApiResponse overview() {
        return ApiResponse.ok(statsService.overview());
    }

    @GetMapping("/transcript")
    @RequireRole(STUDENT)
    public ApiResponse transcript() {
        return ApiResponse.ok(statsService.studentTranscript());
    }
}
