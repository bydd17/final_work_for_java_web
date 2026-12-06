package com.example.homework.domain.enums;

public enum EnrollmentStatus {
    ENROLLED, DROPPED;

    public String label() {
        return this == ENROLLED ? "已选课" : "已退课";
    }
}
