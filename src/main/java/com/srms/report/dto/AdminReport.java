package com.srms.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;


/** Everything on the admin reports page, computed from the database for one date range. */
public record AdminReport(LocalDate from, LocalDate to,
                          BigDecimal revenue, BigDecimal refunds, BigDecimal outstanding, long unpaidInvoices,
                          long bookingsCreated, long nightsSold, BigDecimal occupancyPercent, long activeRooms,
                          ChartData revenueByMonth, ChartData bookingsByStatus, ChartData occupancyByMonth,
                          ChartData tasksByStatus, ChartData tasksByDepartment, ChartData serviceRequestsByStatus,
                          ChartData ratings, ChartData complaintsByCategory,
                          List<TopService> topServices, long attendancePresent, long attendanceLate, long leaveDays,
                          Double averageRating, long reviewCount, long overdueTasks) {

    public record TopService(String name, long requests, BigDecimal revenue) {
    }

}
