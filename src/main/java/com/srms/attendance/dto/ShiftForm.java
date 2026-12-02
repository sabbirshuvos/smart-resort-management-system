package com.srms.attendance.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ShiftForm {

    @NotNull(message = "Choose an employee.")
    private Long employeeId;

    @NotNull(message = "Choose the shift date.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate shiftDate;

    @NotNull(message = "Enter the start time.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime startTime = LocalTime.of(8, 0);

    @NotNull(message = "Enter the end time.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime endTime = LocalTime.of(16, 0);

    @NotBlank(message = "Enter a shift label, for example Morning.")
    @Size(max = 40, message = "Keep the label under 40 characters.")
    private String label = "Morning";

    @Size(max = 200, message = "Keep the notes under 200 characters.")
    private String notes;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public LocalDate getShiftDate() {
        return shiftDate;
    }

    public void setShiftDate(LocalDate shiftDate) {
        this.shiftDate = shiftDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
