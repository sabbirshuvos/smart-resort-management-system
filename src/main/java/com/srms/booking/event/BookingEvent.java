package com.srms.booking.event;

import java.time.LocalDate;

/**
 * Published inside the booking transaction. Billing creates or voids the invoice from it and
 * notifications are sent from it, so those modules never have to be called from the booking code.
 */
public record BookingEvent(Type type, Long bookingId, String reference, Long guestUserId, String roomNumber,
                           LocalDate checkIn, LocalDate checkOut, String note) {

    public enum Type { CREATED, CONFIRMED, REJECTED, CANCELLED, CHECKED_IN, CHECKED_OUT }
}
