package com.example.homework.common;

/**
 * 统一响应结构：code=0 表示成功，非 0 表示业务或系统错误。
 */
public record ApiResponse(int code, String message, Object data) {

    public static ApiResponse ok(Object data) {
        return new ApiResponse(0, "ok", data);
    }

    public static ApiResponse ok() {
        return new ApiResponse(0, "ok", null);
    }

    public static ApiResponse fail(int code, String message) {
        return new ApiResponse(code, message, null);
    }
}
