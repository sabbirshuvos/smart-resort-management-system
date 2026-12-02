package com.srms.billing.entity;

public enum InvoiceStatus {
    ISSUED("Issued"), PARTIALLY_PAID("Partially paid"), PAID("Paid"), CANCELLED("Cancelled");

    private final String label;

    InvoiceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
