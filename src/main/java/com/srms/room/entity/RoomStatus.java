package com.srms.room.entity;

/** ACTIVE rooms are shown on the website and can be booked. INACTIVE is the "deactivated" state. */
public enum RoomStatus {

    ACTIVE("Active"),
    MAINTENANCE("Under maintenance"),
    INACTIVE("Inactive");

    private final String label;

    RoomStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
