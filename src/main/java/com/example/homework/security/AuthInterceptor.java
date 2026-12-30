package com.example.homework.security;

import com.example.homework.common.ApiResponse;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.Role;
import com.example.homework.domain.enums.UserStatus;
import com.example.homework.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenService tokenService;
    private final UserRepository userRepository;

    public AuthInterceptor(TokenService tokenService, UserRepository userRepository) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
        if (token == null || token.isBlank()) {
            token = request.getParameter("token");
        }
        TokenService.TokenPayload payload = tokenService.parse(token);
        if (payload == null) {
            writeError(response, 401, "未登录或登录状态已失效，请重新登录");
            return false;
        }

        User user = userRepository.findById(payload.userId()).orElse(null);
        if (user == null) {
            writeError(response, 401, "账号不存在");
            return false;
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            writeError(response, 403, "账号已被停用，请联系管理员");
            return false;
        }
        UserContext.set(user);

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null) {
            Role[] allowed = requireRole.value();
            boolean matched = Arrays.asList(allowed).contains(user.getRole());
            if (!matched) {
                writeError(response, 403, "当前角色无权访问该功能");
                return false;
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeError(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        String safeMessage = message == null ? "" : message.replace("\"", "'");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + safeMessage
                + "\",\"data\":null}");
    }
}
