package com.srms.booking.service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.booking.entity.BookingStatus;
import com.srms.booking.repository.BookingRepository;

/** Room availability for a date range. A stay occupies the nights from check-in up to (not including) check-out. */
@Service
@Transactional(readOnly = true)
public class AvailabilityService {

    static final Long NO_BOOKING = -1L;

    private final BookingRepository bookings;

    public AvailabilityService(BookingRepository bookings) {
        this.bookings = bookings;
    }

    /** Ids of rooms that hold a confirmed or checked-in booking overlapping the dates. */
    public Set<Long> bookedRoomIds(LocalDate checkIn, LocalDate checkOut) {
        return new HashSet<>(bookings.findBookedRoomIds(BookingStatus.BLOCKING, checkIn, checkOut));
    }

    public boolean isAvailable(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        return !bookings.existsOverlap(roomId, BookingStatus.BLOCKING, checkIn, checkOut, NO_BOOKING);
    }
}
