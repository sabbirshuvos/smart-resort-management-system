package com.srms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Security settings bound from "srms.security.*". No secrets have defaults. */
@ConfigurationProperties(prefix = "srms.security")
public record SecurityProperties(
        @DefaultValue("5") int maxFailedAttempts,
        @DefaultValue("15") int lockMinutes,
        @DefaultValue Admin admin) {

    /** Optional first-run admin account. Leave email and password empty to skip seeding. */
    public record Admin(
            @DefaultValue("") String email,
            @DefaultValue("") String password,
            @DefaultValue("Administrator") String fullName) {

        public boolean isConfigured() {
            return !email.isBlank() && !password.isBlank();
        }
    }
}
