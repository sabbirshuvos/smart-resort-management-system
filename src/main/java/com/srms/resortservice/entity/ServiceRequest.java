package com.srms.resortservice.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.booking.entity.Booking;
import com.srms.common.entity.BaseEntity;
import com.srms.employee.entity.Department;
import com.srms.employee.entity.Employee;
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
@Table(name = "service_requests")
public class ServiceRequest extends BaseEntity {

    @Column(name = "reference", nullable = false, length = 30, updatable = false)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false, updatable = false)
    private Guest guest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, updatable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_item_id", nullable = false, updatable = false)
    private ServiceItem serviceItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, updatable = false)
    private Department department;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    /** Price when requested; later catalogue price changes don't alter it. */
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2, updatable = false)
    private BigDecimal unitPrice;

    @Column(name = "notes", length = 300)
    private String notes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 15)
    private ServiceRequestStatus status = ServiceRequestStatus.REQUESTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id")
    private Employee assignedTo;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected ServiceRequest() {
        // required by JPA
    }

    public ServiceRequest(String reference, Booking booking, ServiceItem item, int quantity, String notes) {
        this.reference = reference;
        this.guest = booking.getGuest();
        this.booking = booking;
        this.serviceItem = item;
        this.department = item.getDepartment();
        this.quantity = quantity;
        this.unitPrice = item.getPrice();
        this.notes = notes;
    }

    public void assignTo(Employee employee) {
        this.assignedTo = employee;
        this.status = ServiceRequestStatus.ASSIGNED;
    }

    public void start() {
        this.status = ServiceRequestStatus.IN_PROGRESS;
    }

    public void complete(LocalDateTime now) {
        this.status = ServiceRequestStatus.COMPLETED;
        this.completedAt = now;
    }

    public void cancel() {
        this.status = ServiceRequestStatus.CANCELLED;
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

    public ServiceItem getServiceItem() {
        return serviceItem;
    }

    public Department getDepartment() {
        return department;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public String getNotes() {
        return notes;
    }

    public ServiceRequestStatus getStatus() {
        return status;
    }

    public Employee getAssignedTo() {
        return assignedTo;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
