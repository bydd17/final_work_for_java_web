package com.example.homework.domain.enums;

public enum UserStatus {
    ACTIVE, DISABLED;

    public String label() {
        return this == ACTIVE ? "正常" : "停用";
    }
}
