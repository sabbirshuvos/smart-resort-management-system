package com.srms.feedback.entity;

public enum ReviewStatus {
    PUBLISHED("Published"), HIDDEN("Hidden");

    private final String label;

    ReviewStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
