package com.srms.attendance.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.srms.attendance.entity.ShiftStatus;

public record ShiftView(Long id, Long employeeId, String employeeName, String employeeCode, String departmentName,
                        LocalDate date, LocalTime start, LocalTime end, String label, String notes, ShiftStatus status) {
}
