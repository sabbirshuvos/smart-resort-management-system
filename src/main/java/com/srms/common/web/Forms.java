package com.srms.common.web;

import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;

/** Helpers for small action forms that show one error message and redirect back. */
public final class Forms {

    private Forms() {
    }

    /** The first validation message, or null when the form is valid. */
    public static String firstError(BindingResult binding) {
        if (!binding.hasErrors()) {
            return null;
        }
        ObjectError error = binding.getAllErrors().get(0);
        return error.getDefaultMessage() == null ? "Please check the form and try again." : error.getDefaultMessage();
    }
}
