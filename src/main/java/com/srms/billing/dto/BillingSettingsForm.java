package com.srms.billing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public class BillingSettingsForm {

    @NotNull(message = "Enter the tax percentage.")
    @DecimalMin(value = "0.00", message = "Tax can't be negative.")
    @DecimalMax(value = "100.00", message = "Tax can't be more than 100%.")
    @Digits(integer = 3, fraction = 2, message = "Use at most 2 decimals.")
    private BigDecimal taxPercent;

    @NotNull(message = "Enter the service charge percentage.")
    @DecimalMin(value = "0.00", message = "The service charge can't be negative.")
    @DecimalMax(value = "100.00", message = "The service charge can't be more than 100%.")
    @Digits(integer = 3, fraction = 2, message = "Use at most 2 decimals.")
    private BigDecimal serviceChargePercent;

    public BigDecimal getTaxPercent() {
        return taxPercent;
    }

    public void setTaxPercent(BigDecimal taxPercent) {
        this.taxPercent = taxPercent;
    }

    public BigDecimal getServiceChargePercent() {
        return serviceChargePercent;
    }

    public void setServiceChargePercent(BigDecimal serviceChargePercent) {
        this.serviceChargePercent = serviceChargePercent;
    }
}
