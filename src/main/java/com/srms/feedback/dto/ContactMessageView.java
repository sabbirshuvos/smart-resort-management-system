package com.srms.feedback.dto;

import java.time.LocalDateTime;

public record ContactMessageView(Long id, String name, String email, String subject, String message, boolean handled,
                                 LocalDateTime createdAt) {
}
