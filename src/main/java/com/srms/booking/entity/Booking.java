package com.srms.booking.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.common.entity.BaseEntity;
import com.srms.room.entity.Room;
import com.srms.user.entity.Guest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A guest's reservation of one room. The price is copied from the room when the booking is made. */
@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {

    @Column(name = "reference", nullable = false, unique = true, length = 30)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private Guest guest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;

    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;

    @Column(name = "guest_count", nullable = false)
    private int guestCount;

    @Column(name = "nights", nullable = false)
    private int nights;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(name = "room_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal roomTotal;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "special_requests", length = 500)
    private String specialRequests;

    @Column(name = "decision_note", length = 500)
    private String decisionNote;

    @Column(name = "decided_by_user_id")
    private Long decidedByUserId;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;

    @Column(name = "checked_out_at")
    private LocalDateTime checkedOutAt;

    protected Booking() {
        // required by JPA
    }

    public Booking(String reference, Guest guest, Room room, LocalDate checkIn, LocalDate checkOut, int guestCount,
                   int nights, BigDecimal pricePerNight, String specialRequests) {
        this.reference = reference;
        this.guest = guest;
        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guestCount = guestCount;
        this.nights = nights;
        this.pricePerNight = pricePerNight;
        this.roomTotal = pricePerNight.multiply(BigDecimal.valueOf(nights));
        this.specialRequests = specialRequests;
    }

    public void confirm(Long userId, String note, LocalDateTime now) {
        this.status = BookingStatus.CONFIRMED;
        this.decidedByUserId = userId;
        this.decisionNote = note;
        this.decidedAt = now;
    }

    public void reject(Long userId, String note, LocalDateTime now) {
        this.status = BookingStatus.REJECTED;
        this.decidedByUserId = userId;
        this.decisionNote = note;
        this.decidedAt = now;
    }

    public void cancel(String note, LocalDateTime now) {
        this.status = BookingStatus.CANCELLED;
        this.decisionNote = note;
        this.cancelledAt = now;
    }

    public void checkIn(LocalDateTime now) {
        this.status = BookingStatus.CHECKED_IN;
        this.checkedInAt = now;
    }

    public void checkOut(LocalDateTime now) {
        this.status = BookingStatus.CHECKED_OUT;
        this.checkedOutAt = now;
    }

    public String getReference() {
        return reference;
    }

    public Guest getGuest() {
        return guest;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public int getGuestCount() {
        return guestCount;
    }

    public int getNights() {
        return nights;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public BigDecimal getRoomTotal() {
        return roomTotal;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public String getDecisionNote() {
        return decisionNote;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }

    public LocalDateTime getCheckedOutAt() {
        return checkedOutAt;
    }
}
