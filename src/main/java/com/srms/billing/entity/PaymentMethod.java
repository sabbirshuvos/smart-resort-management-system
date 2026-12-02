package com.srms.billing.entity;

/** Payment methods. The card, bank and mobile options are demo workflows: no real payment details are ever stored. */
public enum PaymentMethod {
    CASH("Cash at the front desk"),
    CARD_DEMO("Card (demo)"),
    BANK_DEMO("Bank transfer (demo)"),
    MOBILE_DEMO("Mobile wallet (demo)");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
