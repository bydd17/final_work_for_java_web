package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.UserStatus;
import com.example.homework.repository.UserRepository;
import com.example.homework.security.TokenService;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final UserService userService;

    public AuthService(UserRepository userRepository, TokenService tokenService, UserService userService) {
        this.userRepository = userRepository;
        this.tokenService = tokenService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> login(String username, String password) {
        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new BusinessException(401, "账号或密码错误"));
        if (!TokenService.hashPassword(password).equals(user.getPassword())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException(403, "账号已被停用，请联系管理员");
        }
        String token = tokenService.createToken(user.getId(), user.getRole().name());
        return DtoSupport.map(
                "token", token,
                "user", userService.toProfile(user)
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> currentProfile() {
        return userService.profile(UserContext.currentUserId());
    }
}
