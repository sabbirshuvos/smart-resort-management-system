package com.srms.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.srms.auth.validation.PasswordRules;
import com.srms.config.SecurityProperties;
import com.srms.user.entity.RoleName;
import com.srms.user.service.UserService;

/**
 * Creates the first admin from SRMS_ADMIN_EMAIL / SRMS_ADMIN_PASSWORD when no admin exists yet.
 * The admin must choose a new password at first login. The password is never logged.
 * Disabled in the "test" profile so a developer's local .env cannot affect test runs.
 */
@Component
@Profile("!test")
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserService userService;
    private final SecurityProperties securityProperties;

    public AdminSeeder(UserService userService, SecurityProperties securityProperties) {
        this.userService = userService;
        this.securityProperties = securityProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        SecurityProperties.Admin admin = securityProperties.admin();

        if (!admin.isConfigured()) {
            log.info("Admin seed skipped: SRMS_ADMIN_EMAIL and SRMS_ADMIN_PASSWORD are not both set.");
            return;
        }
        if (userService.adminExists()) {
            log.debug("Admin seed skipped: an admin account already exists.");
            return;
        }
        if (!PasswordRules.isStrong(admin.password())) {
            throw new IllegalStateException(
                    "SRMS_ADMIN_PASSWORD does not meet the password policy. " + PasswordRules.MESSAGE);
        }

        userService.createUser(admin.fullName(), admin.email(), admin.password(), RoleName.ADMIN, true);
        log.info("Initial admin account created. The password must be changed at first login.");
    }
}
