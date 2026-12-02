package com.srms.auth.validation;

import java.nio.charset.StandardCharsets;

/** The password policy in one place: 8+ characters, at most 72 bytes (BCrypt limit), a letter and a digit. */
public final class PasswordRules {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;
    public static final String MESSAGE = "Use 8 to 72 characters with at least one letter and one number.";

    private PasswordRules() {
    }

    public static boolean isStrong(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return false;
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        return hasLetter && hasDigit;
    }
}
