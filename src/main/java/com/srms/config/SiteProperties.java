package com.srms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Public-facing details from "srms.site.*". Edit the placeholders in application.yml. */
@ConfigurationProperties(prefix = "srms.site")
public record SiteProperties(
        @DefaultValue("\u09F3") String currencySymbol,
        @DefaultValue("Your resort address, City, Country") String address,
        @DefaultValue("+000 0000 000000") String phone,
        @DefaultValue("info@example.com") String email,
        @DefaultValue("Front desk open 24 hours") String hours) {
}
