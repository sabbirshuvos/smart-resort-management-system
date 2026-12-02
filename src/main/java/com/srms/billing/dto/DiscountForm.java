package com.srms.billing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class DiscountForm {

    @NotNull(message = "Enter the discount amount (0 removes it).")
    @DecimalMin(value = "0.00", message = "The discount can't be negative.")
    @Digits(integer = 8, fraction = 2, message = "Use at most 2 decimals.")
    private BigDecimal amount;

    @Size(max = 200, message = "Keep the reason under 200 characters.")
    private String reason;

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
