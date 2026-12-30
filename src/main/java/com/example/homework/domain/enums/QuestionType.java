package com.example.homework.domain.enums;

public enum QuestionType {
    SINGLE, MULTIPLE, JUDGE, BLANK;

    public String label() {
        return switch (this) {
            case SINGLE -> "单选题";
            case MULTIPLE -> "多选题";
            case JUDGE -> "判断题";
            case BLANK -> "填空题";
        };
    }
}
