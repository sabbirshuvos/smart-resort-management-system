package com.srms.resortservice.entity;

public enum ServiceCategory {
    HOUSEKEEPING("Housekeeping"), LAUNDRY("Laundry"), FOOD("Food & drink"), TRANSPORT("Transport"), ROOM_SERVICE("Room service"),
    SPA("Spa & wellness"), OTHER("Other");

    private final String label;

    ServiceCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
