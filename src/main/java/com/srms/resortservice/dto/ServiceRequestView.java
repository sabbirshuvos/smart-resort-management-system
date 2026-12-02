package com.srms.resortservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.srms.resortservice.entity.ServiceRequestStatus;

public record ServiceRequestView(Long id, String reference, String guestName, Long bookingId, String bookingReference,
                                 String roomNumber, String itemName, String departmentName, Long departmentId, int quantity,
                                 BigDecimal unitPrice, BigDecimal total, String notes, ServiceRequestStatus status,
                                 Long assigneeId, String assigneeName, LocalDateTime createdAt, LocalDateTime completedAt) {
}
