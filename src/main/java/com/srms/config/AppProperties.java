package com.srms.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Business settings bound from the "srms.*" keys in application.yml.
 * Defaults here keep the app startable even if a key is removed.
 */
@ConfigurationProperties(prefix = "srms")
public record AppProperties(
        @DefaultValue("Smart Resort") String resortName,
        @DefaultValue Billing billing,
        @DefaultValue Booking booking,
        @DefaultValue Storage storage) {

    public record Billing(
            @DefaultValue("10.00") BigDecimal taxPercent,
            @DefaultValue("5.00") BigDecimal serviceChargePercent) {
    }

    public record Booking(
            @DefaultValue("24") int freeCancellationHours) {
    }

    public record Storage(
            @DefaultValue("./uploads") String uploadDir) {
    }
}
