package com.example.homework.controller;

import com.example.homework.common.ApiResponse;
import com.example.homework.common.BusinessException;
import com.example.homework.service.AuthService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    @PostMapping("/login")
    public ApiResponse login(@RequestBody LoginRequest request) {
        if (request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new BusinessException("请输入账号与密码");
        }
        return ApiResponse.ok(authService.login(request.username(), request.password()));
    }

    @GetMapping("/me")
    public ApiResponse me() {
        return ApiResponse.ok(authService.currentProfile());
    }

    @PostMapping("/logout")
    public ApiResponse logout() {
        return ApiResponse.ok(Map.of("success", true));
    }
}
