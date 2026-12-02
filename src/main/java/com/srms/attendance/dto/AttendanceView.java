package com.srms.attendance.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.srms.attendance.entity.AttendanceStatus;

public record AttendanceView(Long id, Long employeeId, String employeeName, String employeeCode, String departmentName,
                             LocalDate date, LocalDateTime checkIn, LocalDateTime checkOut, AttendanceStatus status,
                             long workedMinutes) {

    /** For example "7h 30m", or "-" while the person is still on duty. */
    public String workedLabel() {
        return checkOut == null ? "-" : (workedMinutes / 60) + "h " + (workedMinutes % 60) + "m";
    }
}
