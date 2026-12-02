package com.srms.feedback.entity;

public enum ComplaintCategory {
    ROOM("Room"), SERVICE("Service"), STAFF("Staff"), BILLING("Billing"), FACILITIES("Facilities"), OTHER("Other");

    private final String label;

    ComplaintCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
