package com.srms.booking.entity;

import java.util.EnumSet;
import java.util.Set;

public enum BookingStatus {

    PENDING("Pending approval"),
    CONFIRMED("Confirmed"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled"),
    CHECKED_IN("Checked in"),
    CHECKED_OUT("Checked out");

    /** Statuses that hold the room: no other booking may overlap them. */
    public static final Set<BookingStatus> BLOCKING = EnumSet.of(CONFIRMED, CHECKED_IN);

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean blocksRoom() {
        return BLOCKING.contains(this);
    }
}
