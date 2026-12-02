package com.srms.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.srms.booking.entity.BookingStatus;

/** Everything a template needs about one booking. Built inside a transaction from the entity. */
public record BookingView(
        Long id,
        String reference,
        BookingStatus status,
        Long guestId,
        String guestName,
        String guestEmail,
        String guestPhone,
        Long roomId,
        String roomNumber,
        String categoryName,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        int guestCount,
        BigDecimal pricePerNight,
        BigDecimal roomTotal,
        String specialRequests,
        String decisionNote,
        LocalDateTime createdAt,
        LocalDateTime checkedInAt,
        LocalDateTime checkedOutAt,
        boolean guestCanCancel,
        String cancelNotice) {
}
