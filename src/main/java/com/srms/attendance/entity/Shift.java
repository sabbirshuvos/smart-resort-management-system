package com.srms.attendance.entity;

import java.time.LocalDate;
import java.time.LocalTime;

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
@Table(name = "shifts")
public class Shift extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "shift_date", nullable = false)
    private LocalDate shiftDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "label", nullable = false, length = 40)
    private String label;

    @Column(name = "notes", length = 200)
    private String notes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 15)
    private ShiftStatus status = ShiftStatus.SCHEDULED;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    protected Shift() {
        // required by JPA
    }

    public Shift(Employee employee, LocalDate shiftDate, LocalTime startTime, LocalTime endTime, String label,
                 String notes, Long createdByUserId) {
        this.employee = employee;
        this.shiftDate = shiftDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.label = label;
        this.notes = notes;
        this.createdByUserId = createdByUserId;
    }

    public void cancel(String reason) {
        this.status = ShiftStatus.CANCELLED;
        if (reason != null) {
            this.notes = reason;
        }
    }

    public Employee getEmployee() {
        return employee;
    }

    public LocalDate getShiftDate() {
        return shiftDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getLabel() {
        return label;
    }

    public String getNotes() {
        return notes;
    }

    public ShiftStatus getStatus() {
        return status;
    }
}
