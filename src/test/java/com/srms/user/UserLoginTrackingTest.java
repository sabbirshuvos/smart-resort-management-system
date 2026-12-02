package com.srms.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.srms.user.entity.Role;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;

class UserLoginTrackingTest {

    private static final Duration LOCK = Duration.ofMinutes(15);
    private final LocalDateTime now = LocalDateTime.of(2026, 1, 1, 10, 0);

    private User newUser() {
        return new User("a@example.com", "hash", "A User", new Role(RoleName.GUEST));
    }

    @Test
    void locksAccountOnTheFifthFailure() {
        User user = newUser();
        for (int i = 0; i < 4; i++) {
            assertThat(user.recordFailedLogin(now, 5, LOCK)).isFalse();
        }
        assertThat(user.recordFailedLogin(now, 5, LOCK)).isTrue();

        assertThat(user.isLocked(now.plusMinutes(1))).isTrue();
        assertThat(user.isLocked(now.plusMinutes(16))).isFalse();
    }

    @Test
    void expiredLockGivesAFreshSetOfAttempts() {
        User user = newUser();
        for (int i = 0; i < 5; i++) {
            user.recordFailedLogin(now, 5, LOCK);
        }

        boolean lockedAgain = user.recordFailedLogin(now.plusMinutes(20), 5, LOCK);

        assertThat(lockedAgain).isFalse();
        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void successfulLoginClearsFailuresAndLock() {
        User user = newUser();
        for (int i = 0; i < 5; i++) {
            user.recordFailedLogin(now, 5, LOCK);
        }

        user.recordSuccessfulLogin(now.plusMinutes(30));

        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.getLastLoginAt()).isEqualTo(now.plusMinutes(30));
    }

    @Test
    void changingPasswordClearsTheChangeRequiredFlag() {
        User user = newUser();
        user.setPasswordChangeRequired(true);

        user.changePassword("newHash");

        assertThat(user.getPasswordHash()).isEqualTo("newHash");
        assertThat(user.isPasswordChangeRequired()).isFalse();
    }
}
