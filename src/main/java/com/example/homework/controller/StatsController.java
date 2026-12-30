package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.StatsService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

import static com.example.homework.domain.enums.Role.ADMIN;
import static com.example.homework.domain.enums.Role.STUDENT;
import static com.example.homework.domain.enums.Role.TEACHER;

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

    @GetMapping("/teaching-class/{id}/export")
    @RequireRole({ADMIN, TEACHER})
    public ResponseEntity<byte[]> exportGrades(@PathVariable Long id) {
        StatsService.ExportedCsv csv = statsService.exportTeachingClassGrades(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(csv.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(csv.content().getBytes(StandardCharsets.UTF_8));
    }
}
