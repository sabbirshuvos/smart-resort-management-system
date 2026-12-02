package com.srms.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Invoice arithmetic in one place so it is easy to test.
 * Order: discount is taken off the subtotal, the service charge is a percentage of that, and tax is a
 * percentage of (discounted subtotal + service charge). All results use 2 decimals, rounded half up.
 */
public final class BillingCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private BillingCalculator() {
    }

    public record Totals(BigDecimal subtotal, BigDecimal discount, BigDecimal serviceCharge, BigDecimal tax, BigDecimal total) {
    }

    public static Totals calculate(BigDecimal subtotal, BigDecimal discount, BigDecimal servicePercent, BigDecimal taxPercent) {
        BigDecimal sub = money(subtotal);
        BigDecimal disc = money(discount).min(sub).max(BigDecimal.ZERO);
        BigDecimal taxable = sub.subtract(disc);
        BigDecimal service = percentOf(taxable, servicePercent);
        BigDecimal tax = percentOf(taxable.add(service), taxPercent);
        return new Totals(sub, disc, service, tax, taxable.add(service).add(tax));
    }

    public static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return money(amount).multiply(percent == null ? BigDecimal.ZERO : percent)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }
}
