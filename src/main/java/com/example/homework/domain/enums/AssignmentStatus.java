package com.example.homework.domain.enums;

public enum AssignmentStatus {
    DRAFT, PUBLISHED, CLOSED;

    public String label() {
        return switch (this) {
            case DRAFT -> "草稿";
            case PUBLISHED -> "已发布";
            case CLOSED -> "已截止";
        };
    }
}
