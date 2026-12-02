package com.srms.billing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ChargeForm {

    @NotBlank(message = "Describe the charge.")
    @Size(max = 200, message = "Keep the description under 200 characters.")
    private String description;

    @NotNull(message = "Enter a quantity.")
    @Min(value = 1, message = "Quantity must be at least 1.")
    @Max(value = 999, message = "Quantity is too large.")
    private Integer quantity = 1;

    @NotNull(message = "Enter the unit price.")
    @DecimalMin(value = "0.00", message = "The price can't be negative.")
    @Digits(integer = 8, fraction = 2, message = "Use at most 2 decimals.")
    private BigDecimal unitPrice;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
