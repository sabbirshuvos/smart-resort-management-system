package com.srms.auth.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.srms.auth.dto.RegistrationForm;
import com.srms.auth.security.AppUserDetails;
import com.srms.auth.service.RegistrationService;
import com.srms.common.exception.BusinessRuleException;
import com.srms.config.SecurityProperties;

import jakarta.validation.Valid;

/** Login and guest registration pages. The login POST itself is handled by Spring Security. */
@Controller
public class AuthController {

    private static final String EMAIL_TAKEN = "An account with this email already exists.";

    private final RegistrationService registrationService;
    private final SecurityProperties securityProperties;

    public AuthController(RegistrationService registrationService, SecurityProperties securityProperties) {
        this.registrationService = registrationService;
        this.securityProperties = securityProperties;
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal AppUserDetails user, Model model) {
        if (user != null) {
            return "redirect:/dashboard";
        }
        model.addAttribute("lockMinutes", securityProperties.lockMinutes());
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(@AuthenticationPrincipal AppUserDetails user, Model model) {
        if (user != null) {
            return "redirect:/dashboard";
        }
        model.addAttribute("registrationForm", new RegistrationForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
                           BindingResult bindingResult) {

        if (!bindingResult.hasFieldErrors("password")
                && !bindingResult.hasFieldErrors("confirmPassword")
                && form.getPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }
        if (!bindingResult.hasFieldErrors("password")
                && !bindingResult.hasFieldErrors("email")
                && form.getPassword() != null
                && form.getEmail() != null
                && form.getPassword().equalsIgnoreCase(form.getEmail().trim())) {
            bindingResult.rejectValue("password", "password.sameAsEmail",
                    "Choose a password that is different from your email.");
        }
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            registrationService.registerGuest(form);
        } catch (BusinessRuleException | DataIntegrityViolationException ex) {
            bindingResult.rejectValue("email", "email.taken", EMAIL_TAKEN);
            return "auth/register";
        }
        return "redirect:/login?registered";
    }
}
