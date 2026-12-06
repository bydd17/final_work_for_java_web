package com.example.homework.security;

import com.example.homework.common.BusinessException;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.Role;

/** 基于 ThreadLocal 的当前登录用户上下文 */
public final class UserContext {

    private static final ThreadLocal<User> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(User user) {
        HOLDER.set(user);
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static User currentUser() {
        User user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(401, "未登录或登录状态已失效");
        }
        return user;
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static Role currentRole() {
        return currentUser().getRole();
    }

    public static boolean isAdmin() {
        return currentRole() == Role.ADMIN;
    }

    public static boolean isTeacher() {
        return currentRole() == Role.TEACHER;
    }

    public static boolean isStudent() {
        return currentRole() == Role.STUDENT;
    }
}
