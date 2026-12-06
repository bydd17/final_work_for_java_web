package com.example.homework.domain.enums;

public enum AssignmentType {
    CODING, EXERCISE, REPORT, PROJECT;

    public String label() {
        return switch (this) {
            case CODING -> "编程题";
            case EXERCISE -> "习题";
            case REPORT -> "实验报告";
            case PROJECT -> "课程项目";
        };
    }
}
