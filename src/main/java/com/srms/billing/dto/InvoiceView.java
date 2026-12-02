package com.srms.billing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.srms.billing.entity.InvoiceStatus;
import com.srms.billing.entity.LineType;
import com.srms.billing.entity.PaymentMethod;
import com.srms.billing.entity.PaymentType;

public record InvoiceView(
        Long id,
        String number,
        Long bookingId,
        String bookingReference,
        String guestName,
        String guestEmail,
        InvoiceStatus status,
        List<LineView> lines,
        List<PaymentView> payments,
        BigDecimal subtotal,
        BigDecimal discount,
        String discountReason,
        BigDecimal servicePercent,
        BigDecimal serviceCharge,
        BigDecimal taxPercent,
        BigDecimal tax,
        BigDecimal total,
        BigDecimal amountPaid,
        BigDecimal balance,
        LocalDateTime issuedAt,
        boolean open) {

    public record LineView(LineType type, String description, int quantity, BigDecimal unitPrice, BigDecimal amount) {
    }

    public record PaymentView(Long id, PaymentType type, PaymentMethod method, BigDecimal amount, String reference,
                              String note, LocalDateTime paidAt) {
    }
}
