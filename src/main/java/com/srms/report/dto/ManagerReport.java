package com.srms.report.dto;

import java.time.LocalDate;

/** Department-only report for a Manager. */
public record ManagerReport(LocalDate from, LocalDate to, String departmentName, long activeStaff,
                            ChartData tasksByStatus, long overdueTasks, ChartData serviceRequestsByStatus,
                            long attendancePresent, long attendanceLate, long leaveDays, ChartData attendanceByDay) {
}
