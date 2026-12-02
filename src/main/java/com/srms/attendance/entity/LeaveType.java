package com.srms.attendance.entity;

public enum LeaveType {
    ANNUAL("Annual leave"), SICK("Sick leave"), CASUAL("Casual leave"), UNPAID("Unpaid leave");

    private final String label;

    LeaveType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
