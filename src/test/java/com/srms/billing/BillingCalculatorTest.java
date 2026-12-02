package com.srms.billing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/** Pure arithmetic tests: no Spring context needed. */
class BillingCalculatorTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void appliesServiceChargeThenTaxOnTheDiscountedSubtotal() {
        BillingCalculator.Totals t = BillingCalculator.calculate(d("1000.00"), d("100.00"), d("5"), d("10"));
        assertThat(t.subtotal()).isEqualByComparingTo("1000.00");
        assertThat(t.discount()).isEqualByComparingTo("100.00");
        assertThat(t.serviceCharge()).isEqualByComparingTo("45.00");   // 5% of 900
        assertThat(t.tax()).isEqualByComparingTo("94.50");             // 10% of 945
        assertThat(t.total()).isEqualByComparingTo("1039.50");
    }

    @Test
    void discountCanNeverExceedSubtotalOrGoNegative() {
        assertThat(BillingCalculator.calculate(d("200"), d("500"), d("5"), d("10")).total()).isEqualByComparingTo("0.00");
        assertThat(BillingCalculator.calculate(d("200"), d("-50"), d("0"), d("0")).total()).isEqualByComparingTo("200.00");
    }

    @Test
    void roundsHalfUpToTwoDecimals() {
        // 33.33 * 5% = 1.6665 -> 1.67
        assertThat(BillingCalculator.percentOf(d("33.33"), d("5"))).isEqualByComparingTo("1.67");
    }

    @Test
    void nullsAreTreatedAsZero() {
        BillingCalculator.Totals t = BillingCalculator.calculate(null, null, null, null);
        assertThat(t.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void zeroPercentagesLeaveTheSubtotalUnchanged() {
        assertThat(BillingCalculator.calculate(d("750.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO).total())
                .isEqualByComparingTo("750.00");
    }
}
