package com.srms.feedback.entity;

public enum ComplaintStatus {
    OPEN("Open"), IN_REVIEW("In review"), RESOLVED("Resolved"), CLOSED("Closed");

    private final String label;

    ComplaintStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFinished() {
        return this == RESOLVED || this == CLOSED;
    }
}
