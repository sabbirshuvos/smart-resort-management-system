package com.srms.task.entity;

public enum TaskStatus {
    PENDING("Pending"), IN_PROGRESS("In progress"), COMPLETED("Completed"), CANCELLED("Cancelled");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFinished() {
        return this == COMPLETED || this == CANCELLED;
    }
}
