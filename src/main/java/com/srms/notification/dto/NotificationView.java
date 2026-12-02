package com.srms.notification.dto;

import java.time.LocalDateTime;

public record NotificationView(Long id, String title, String message, String link, boolean read, LocalDateTime createdAt) {
}
