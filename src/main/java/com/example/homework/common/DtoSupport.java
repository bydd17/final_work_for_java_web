package com.example.homework.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/** 轻量 DTO 构造工具，便于在事务内将实体映射为前端友好的结构 */
public final class DtoSupport {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DtoSupport() {
    }

    public static Map<String, Object> map(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }

    /** 从请求体安全取数字 id，缺失或非法时抛 400 业务异常而不是 NumberFormatException */
    public static Long requireId(Map<String, Object> body, String key) {
        Object raw = body == null ? null : body.get(key);
        if (raw == null || String.valueOf(raw).isBlank() || "null".equals(String.valueOf(raw))) {
            throw new BusinessException("缺少必要参数：" + key);
        }
        try {
            return Long.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("参数 " + key + " 应为数字：" + raw);
        }
    }

    public static Long optionalId(Map<String, Object> body, String key) {
        Object raw = body == null ? null : body.get(key);
        if (raw == null || String.valueOf(raw).isBlank() || "null".equals(String.valueOf(raw))) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("参数 " + key + " 应为数字：" + raw);
        }
    }

    public static String fmt(LocalDateTime time) {
        return time == null ? null : time.format(DATE_TIME);
    }

    public static String fmt(java.time.LocalDate date) {
        return date == null ? null : date.toString();
    }
}
