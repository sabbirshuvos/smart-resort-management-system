package com.srms.booking.dto;

import java.io.Serializable;
import java.time.LocalDate;

import org.springframework.web.util.UriComponentsBuilder;

/**
 * What a signed-out visitor wanted to book, kept in the session so they can continue after signing in.
 * The target is built only from the room id and dates, never from a URL supplied by the visitor.
 */
public record BookingIntent(Long roomId, LocalDate checkIn, LocalDate checkOut, Integer guests) implements Serializable {

    public static final String SESSION_KEY = "SRMS_BOOKING_INTENT";

    /** Where the guest goes after signing in: the booking form, pre-filled with what they chose. */
    public String targetPath() {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/guest/bookings/new").queryParam("roomId", roomId);
        if (checkIn != null) {
            builder.queryParam("checkIn", checkIn);
        }
        if (checkOut != null) {
            builder.queryParam("checkOut", checkOut);
        }
        if (guests != null) {
            builder.queryParam("guests", guests);
        }
        return builder.build().encode().toUriString();
    }
}
