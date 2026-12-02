package com.srms.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CurrentUserAdviceTest {

    @Test
    void usesFirstLettersOfFirstAndLastName() {
        assertThat(CurrentUserAdvice.initials("amina rahman")).isEqualTo("AR");
        assertThat(CurrentUserAdvice.initials("Mohammad Abdul Karim")).isEqualTo("MK");
    }

    @Test
    void singleNameGivesOneLetter() {
        assertThat(CurrentUserAdvice.initials("Administrator")).isEqualTo("A");
    }

    @Test
    void blankNameGivesPlaceholder() {
        assertThat(CurrentUserAdvice.initials("  ")).isEqualTo("?");
    }
}
