package com.srms.attendance.entity;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.common.entity.BaseEntity;
import com.srms.employee.entity.Employee;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "attendance_records")
public class AttendanceRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Column(name = "check_in_at", nullable = false)
    private LocalDateTime checkInAt;

    @Column(name = "check_out_at")
    private LocalDateTime checkOutAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 10)
    private AttendanceStatus status;

    protected AttendanceRecord() {
        // required by JPA
    }

    public AttendanceRecord(Employee employee, LocalDate workDate, LocalDateTime checkInAt, AttendanceStatus status) {
        this.employee = employee;
        this.workDate = workDate;
        this.checkInAt = checkInAt;
        this.status = status;
    }

    public void checkOut(LocalDateTime at) {
        this.checkOutAt = at;
    }

    /** Minutes between check-in and check-out, or 0 while still on duty. */
    public long workedMinutes() {
        return checkOutAt == null ? 0 : Duration.between(checkInAt, checkOutAt).toMinutes();
    }

    public Employee getEmployee() {
        return employee;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public LocalDateTime getCheckInAt() {
        return checkInAt;
    }

    public LocalDateTime getCheckOutAt() {
        return checkOutAt;
    }

    public AttendanceStatus getStatus() {
        return status;
    }
}
