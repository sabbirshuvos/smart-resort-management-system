package com.srms.billing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.srms.billing.entity.InvoiceStatus;

public record InvoiceRow(Long id, String number, Long bookingId, String bookingReference, String guestName,
                         InvoiceStatus status, BigDecimal total, BigDecimal amountPaid, BigDecimal balance,
                         LocalDateTime issuedAt) {
}
