package com.srms.feedback.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.booking.entity.Booking;
import com.srms.common.entity.BaseEntity;
import com.srms.employee.entity.Department;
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
@Table(name = "complaints")
public class Complaint extends BaseEntity {

    @Column(name = "reference", nullable = false, length = 30, updatable = false)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false, updatable = false)
    private Guest guest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", updatable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "category", nullable = false, length = 20)
    private ComplaintCategory category;

    @Column(name = "subject", nullable = false, length = 120)
    private String subject;

    @Column(name = "description", nullable = false, length = 1500)
    private String description;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 12)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(name = "response", length = 1000)
    private String response;

    @Column(name = "resolved_by_user_id")
    private Long resolvedByUserId;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    protected Complaint() {
        // required by JPA
    }

    public Complaint(String reference, Guest guest, Booking booking, ComplaintCategory category, String subject, String description) {
        this.reference = reference;
        this.guest = guest;
        this.booking = booking;
        this.category = category;
        this.subject = subject;
        this.description = description;
    }

    public void assignDepartment(Department department) {
        this.department = department;
        if (this.status == ComplaintStatus.OPEN) {
            this.status = ComplaintStatus.IN_REVIEW;
        }
    }

    public void markInReview() {
        this.status = ComplaintStatus.IN_REVIEW;
    }

    public void resolve(Long userId, String response, LocalDateTime now) {
        this.status = ComplaintStatus.RESOLVED;
        this.response = response;
        this.resolvedByUserId = userId;
        this.resolvedAt = now;
    }

    public void close(Long userId, LocalDateTime now) {
        this.status = ComplaintStatus.CLOSED;
        this.resolvedByUserId = userId;
        this.resolvedAt = now;
    }

    public String getReference() {
        return reference;
    }

    public Guest getGuest() {
        return guest;
    }

    public Booking getBooking() {
        return booking;
    }

    public ComplaintCategory getCategory() {
        return category;
    }

    public String getSubject() {
        return subject;
    }

    public String getDescription() {
        return description;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public Department getDepartment() {
        return department;
    }

    public String getResponse() {
        return response;
    }

    public Long getResolvedByUserId() {
        return resolvedByUserId;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }
}
