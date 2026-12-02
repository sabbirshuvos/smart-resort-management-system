package com.srms.auth.controller;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.auth.dto.ChangePasswordForm;
import com.srms.auth.security.AppUserDetails;
import com.srms.auth.security.CustomUserDetailsService;
import com.srms.common.exception.BusinessRuleException;
import com.srms.user.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/** Pages every signed-in user can use, whatever their role. */
@Controller
@RequestMapping("/account")
public class AccountController {

    private final UserService userService;
    private final CustomUserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AccountController(UserService userService, CustomUserDetailsService userDetailsService) {
        this.userService = userService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/password")
    public String passwordPage(@AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("changePasswordForm", new ChangePasswordForm());
        model.addAttribute("forced", user != null && user.isPasswordChangeRequired());
        return "account/change-password";
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("changePasswordForm") ChangePasswordForm form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal AppUserDetails user,
                                 Model model,
                                 HttpServletRequest request,
                                 HttpServletResponse response,
                                 RedirectAttributes redirectAttributes) {
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("forced", user.isPasswordChangeRequired());

        if (!bindingResult.hasFieldErrors("newPassword")
                && !bindingResult.hasFieldErrors("confirmPassword")
                && form.getNewPassword() != null
                && !form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }
        if (!bindingResult.hasFieldErrors("newPassword")
                && form.getNewPassword() != null
                && form.getNewPassword().equalsIgnoreCase(user.getUsername())) {
            bindingResult.rejectValue("newPassword", "password.sameAsEmail",
                    "Choose a password that is different from your email.");
        }
        if (bindingResult.hasErrors()) {
            return "account/change-password";
        }

        try {
            userService.changePassword(user.getId(), form.getCurrentPassword(), form.getNewPassword());
        } catch (BusinessRuleException ex) {
            String field = ex.getMessage().startsWith("Your current") ? "currentPassword" : "newPassword";
            bindingResult.rejectValue(field, "password.rule", ex.getMessage());
            return "account/change-password";
        }

        refreshAuthentication(user.getUsername(), request, response);
        redirectAttributes.addFlashAttribute("successMessage", "Your password was changed.");
        return "redirect:/dashboard";
    }

    /** Replaces the session's principal so the "password change required" flag is cleared at once. */
    private void refreshAuthentication(String email, HttpServletRequest request, HttpServletResponse response) {
        AppUserDetails fresh = userDetailsService.loadAppUser(email);
        fresh.eraseCredentials();
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(fresh, null, fresh.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
