package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.security.RequireRole;
import com.example.homework.service.OrgService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.example.homework.domain.enums.Role.ADMIN;

@RestController
@RequestMapping("/api/org")
public class OrgController {

    private final OrgService orgService;

    public OrgController(OrgService orgService) {
        this.orgService = orgService;
    }

    @GetMapping("/majors")
    public ApiResponse majors() {
        return ApiResponse.ok(orgService.majors());
    }

    @PostMapping("/majors")
    @RequireRole(ADMIN)
    public ApiResponse createMajor(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(orgService.saveMajor(null, body));
    }

    @PutMapping("/majors/{id}")
    @RequireRole(ADMIN)
    public ApiResponse updateMajor(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(orgService.saveMajor(id, body));
    }

    @DeleteMapping("/majors/{id}")
    @RequireRole(ADMIN)
    public ApiResponse deleteMajor(@PathVariable Long id) {
        orgService.deleteMajor(id);
        return ApiResponse.ok();
    }

    @GetMapping("/classes")
    public ApiResponse classes(@RequestParam(required = false) Long majorId) {
        return ApiResponse.ok(orgService.clazzes(majorId));
    }

    @PostMapping("/classes")
    @RequireRole(ADMIN)
    public ApiResponse createClazz(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(orgService.saveClazz(null, body));
    }

    @PutMapping("/classes/{id}")
    @RequireRole(ADMIN)
    public ApiResponse updateClazz(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(orgService.saveClazz(id, body));
    }

    @DeleteMapping("/classes/{id}")
    @RequireRole(ADMIN)
    public ApiResponse deleteClazz(@PathVariable Long id) {
        orgService.deleteClazz(id);
        return ApiResponse.ok();
    }
}
