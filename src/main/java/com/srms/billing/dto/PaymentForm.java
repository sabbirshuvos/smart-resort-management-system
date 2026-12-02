package com.srms.billing.dto;

import java.math.BigDecimal;

import com.srms.billing.entity.PaymentMethod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PaymentForm {

    @NotNull(message = "Enter the amount.")
    @DecimalMin(value = "0.01", message = "The amount must be more than zero.")
    @Digits(integer = 8, fraction = 2, message = "Use at most 2 decimals.")
    private BigDecimal amount;

    @NotNull(message = "Choose a payment method.")
    private PaymentMethod method = PaymentMethod.CASH;

    @Size(max = 60, message = "Keep the reference under 60 characters.")
    private String reference;

    @Size(max = 200, message = "Keep the note under 200 characters.")
    private String note;

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
