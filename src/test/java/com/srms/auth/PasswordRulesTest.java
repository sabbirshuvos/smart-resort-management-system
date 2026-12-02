package com.srms.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.srms.auth.validation.PasswordRules;

class PasswordRulesTest {

    @Test
    void acceptsLongEnoughPasswordWithLetterAndDigit() {
        assertThat(PasswordRules.isStrong("Secret123")).isTrue();
    }

    @Test
    void rejectsShortPassword() {
        assertThat(PasswordRules.isStrong("Ab1")).isFalse();
    }

    @Test
    void rejectsPasswordWithoutDigit() {
        assertThat(PasswordRules.isStrong("OnlyLettersHere")).isFalse();
    }

    @Test
    void rejectsPasswordWithoutLetter() {
        assertThat(PasswordRules.isStrong("1234567890")).isFalse();
    }

    @Test
    void rejectsPasswordLongerThan72Bytes() {
        assertThat(PasswordRules.isStrong("a1" + "x".repeat(71))).isFalse();
        assertThat(PasswordRules.isStrong("a1" + "x".repeat(70))).isTrue();
    }

    @Test
    void rejectsNull() {
        assertThat(PasswordRules.isStrong(null)).isFalse();
    }
}
