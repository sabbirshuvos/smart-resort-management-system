package com.srms.billing.entity;

import java.math.BigDecimal;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** The single row holding the current tax and service-charge percentages (editable by Admin). */
@Entity
@Table(name = "billing_settings")
public class BillingSettings extends BaseEntity {

    @Column(name = "tax_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxPercent;

    @Column(name = "service_charge_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal serviceChargePercent;

    protected BillingSettings() {
        // required by JPA
    }

    public BillingSettings(BigDecimal taxPercent, BigDecimal serviceChargePercent) {
        this.taxPercent = taxPercent;
        this.serviceChargePercent = serviceChargePercent;
    }

    public void update(BigDecimal taxPercent, BigDecimal serviceChargePercent) {
        this.taxPercent = taxPercent;
        this.serviceChargePercent = serviceChargePercent;
    }

    public BigDecimal getTaxPercent() {
        return taxPercent;
    }

    public BigDecimal getServiceChargePercent() {
        return serviceChargePercent;
    }
}
