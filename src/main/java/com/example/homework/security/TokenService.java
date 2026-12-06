package com.example.homework.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 轻量级 HMAC-SHA256 令牌服务（避免引入额外安全框架，便于课程作业部署）。
 * 令牌格式：base64url(userId:role:expireAt) + "." + base64url(hmac)
 */
@Service
public class TokenService {

    private final byte[] secret;
    private final long ttlMillis;

    public TokenService(@Value("${app.token.secret}") String secret,
                        @Value("${app.token.ttl-hours:12}") long ttlHours) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlMillis = ttlHours * 3600_000L;
    }

    public record TokenPayload(Long userId, String role, long expireAt) {
    }

    public String createToken(Long userId, String role) {
        long expireAt = System.currentTimeMillis() + ttlMillis;
        String payload = userId + ":" + role + ":" + expireAt;
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "." + sign(encoded);
    }

    public TokenPayload parse(String token) {
        if (token == null || !token.contains(".")) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            return null;
        }
        if (!sign(parts[0]).equals(parts[1])) {
            return null;
        }
        try {
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String[] fields = payload.split(":");
            long expireAt = Long.parseLong(fields[2]);
            if (expireAt < System.currentTimeMillis()) {
                return null;
            }
            return new TokenPayload(Long.parseLong(fields[0]), fields[1], expireAt);
        } catch (Exception e) {
            return null;
        }
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    /** 口令摘要（演示系统使用加盐 SHA-256，生产环境应替换为 BCrypt） */
    public static String hashPassword(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(("cs-homework:" + raw).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("口令摘要失败", e);
        }
    }
}
