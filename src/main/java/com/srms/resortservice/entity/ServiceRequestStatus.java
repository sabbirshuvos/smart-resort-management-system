package com.srms.resortservice.entity;

public enum ServiceRequestStatus {
    REQUESTED("Requested"), ASSIGNED("Assigned"), IN_PROGRESS("In progress"), COMPLETED("Completed"), CANCELLED("Cancelled");

    private final String label;

    ServiceRequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFinished() {
        return this == COMPLETED || this == CANCELLED;
    }
}
