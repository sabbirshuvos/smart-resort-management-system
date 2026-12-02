package com.srms.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.srms.auth.security.AppUserDetails;

/** Gives every template the signed-in user's name, role and initials (used by the dashboard sidebar). */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute
    public void addCurrentUser(@AuthenticationPrincipal AppUserDetails user, Model model) {
        if (user == null) {
            return;
        }
        model.addAttribute("displayName", user.getFullName());
        model.addAttribute("roleLabel", user.getRoleName().getLabel());
        model.addAttribute("currentRole", user.getRoleName().name());
        model.addAttribute("dashboardPath", user.getRoleName().getDashboardPath());
        model.addAttribute("userInitials", initials(user.getFullName()));
    }

    static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }
}
