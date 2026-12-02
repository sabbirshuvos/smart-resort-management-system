package com.srms.booking.repository;

import java.time.LocalDate;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.srms.booking.entity.Booking;
import com.srms.booking.entity.BookingStatus;

/** Optional filters for the admin booking list. */
public final class BookingSpecifications {

    private BookingSpecifications() {
    }

    public static Specification<Booking> hasStatus(BookingStatus status) {
        return status == null ? (r, q, cb) -> cb.conjunction() : (r, q, cb) -> cb.equal(r.get("status"), status);
    }

    public static Specification<Booking> checkInFrom(LocalDate from) {
        return from == null ? (r, q, cb) -> cb.conjunction()
                : (r, q, cb) -> cb.greaterThanOrEqualTo(r.get("checkIn"), from);
    }

    public static Specification<Booking> checkInTo(LocalDate to) {
        return to == null ? (r, q, cb) -> cb.conjunction()
                : (r, q, cb) -> cb.lessThanOrEqualTo(r.get("checkIn"), to);
    }

    /** Matches the reference, the guest name or email, or the room number. */
    public static Specification<Booking> matches(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return (r, q, cb) -> cb.conjunction();
        }
        String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (r, q, cb) -> {
            var user = r.join("guest").join("user");
            return cb.or(
                    cb.like(cb.lower(r.get("reference")), pattern, '\\'),
                    cb.like(cb.lower(user.get("fullName")), pattern, '\\'),
                    cb.like(cb.lower(user.get("email")), pattern, '\\'),
                    cb.like(cb.lower(r.get("room").get("roomNumber")), pattern, '\\'));
        };
    }
}
