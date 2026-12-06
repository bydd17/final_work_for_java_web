package com.example.homework.domain.enums;

public enum SubmissionStatus {
    SUBMITTED, GRADED, RETURNED;

    public String label() {
        return switch (this) {
            case SUBMITTED -> "待批阅";
            case GRADED -> "已批阅";
            case RETURNED -> "已退回";
        };
    }
}
