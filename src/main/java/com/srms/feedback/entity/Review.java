package com.srms.feedback.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.booking.entity.Booking;
import com.srms.common.entity.BaseEntity;
import com.srms.user.entity.Guest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "reviews")
public class Review extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false, updatable = false)
    private Guest guest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, updatable = false)
    private Booking booking;

    @Column(name = "rating", nullable = false)
    private int rating;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "comment", nullable = false, length = 1500)
    private String comment;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 12)
    private ReviewStatus status = ReviewStatus.PUBLISHED;

    @Column(name = "admin_reply", length = 500)
    private String adminReply;

    protected Review() {
        // required by JPA
    }

    public Review(Booking booking, int rating, String title, String comment) {
        this.guest = booking.getGuest();
        this.booking = booking;
        this.rating = rating;
        this.title = title;
        this.comment = comment;
    }

    public void setStatus(ReviewStatus status) {
        this.status = status;
    }

    public void setAdminReply(String adminReply) {
        this.adminReply = adminReply;
    }

    public Guest getGuest() {
        return guest;
    }

    public Booking getBooking() {
        return booking;
    }

    public int getRating() {
        return rating;
    }

    public String getTitle() {
        return title;
    }

    public String getComment() {
        return comment;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public String getAdminReply() {
        return adminReply;
    }
}
