package com.srms.attendance.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.srms.attendance.entity.LeaveStatus;
import com.srms.attendance.entity.LeaveType;

public record LeaveView(Long id, Long employeeId, String employeeName, String employeeCode, String departmentName,
                        boolean employeeIsManager, LeaveType type, LocalDate start, LocalDate end, int days,
                        String reason, LeaveStatus status, String decisionNote, LocalDateTime decidedAt,
                        LocalDateTime createdAt) {
}
