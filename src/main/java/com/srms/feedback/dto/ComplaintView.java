package com.srms.feedback.dto;

import java.time.LocalDateTime;

import com.srms.feedback.entity.ComplaintCategory;
import com.srms.feedback.entity.ComplaintStatus;

public record ComplaintView(Long id, String reference, String guestName, Long bookingId, String bookingReference,
                            ComplaintCategory category, String subject, String description, ComplaintStatus status,
                            Long departmentId, String departmentName, String response, LocalDateTime createdAt,
                            LocalDateTime resolvedAt) {
}
