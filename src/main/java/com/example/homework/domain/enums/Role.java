package com.example.homework.domain.enums;

public enum Role {
    ADMIN, TEACHER, STUDENT;

    public String label() {
        return switch (this) {
            case ADMIN -> "管理员";
            case TEACHER -> "教师";
            case STUDENT -> "学生";
        };
    }
}
