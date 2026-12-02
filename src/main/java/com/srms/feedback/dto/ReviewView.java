package com.srms.feedback.dto;

import java.time.LocalDateTime;

import com.srms.feedback.entity.ReviewStatus;

public record ReviewView(Long id, String guestName, int rating, String title, String comment, ReviewStatus status,
                         String adminReply, String roomType, LocalDateTime createdAt) {
}
