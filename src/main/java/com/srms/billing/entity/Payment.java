package com.srms.billing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A payment or refund against an invoice. Only a reference is kept, never card or bank details. */
@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "payment_type", nullable = false, length = 10)
    private PaymentType paymentType;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "method", nullable = false, length = 20)
    private PaymentMethod method;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "reference", length = 60)
    private String reference;

    @Column(name = "note", length = 200)
    private String note;

    @Column(name = "recorded_by_user_id", nullable = false)
    private Long recordedByUserId;

    @Column(name = "paid_at", nullable = false)
    private LocalDateTime paidAt;

    protected Payment() {
        // required by JPA
    }

    Payment(Invoice invoice, PaymentType type, PaymentMethod method, BigDecimal amount, String reference,
            String note, Long recordedByUserId, LocalDateTime paidAt) {
        this.invoice = invoice;
        this.paymentType = type;
        this.method = method;
        this.amount = amount;
        this.reference = reference;
        this.note = note;
        this.recordedByUserId = recordedByUserId;
        this.paidAt = paidAt;
    }

    public Invoice getInvoice() {
        return invoice;
    }

    public PaymentType getPaymentType() {
        return paymentType;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
