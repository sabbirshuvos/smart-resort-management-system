package com.srms.common.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.srms.auth.security.AppUserDetails;

/** The signed-in user, for service code that records who made a change. */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** @return the id of the signed-in user, or null when nobody is signed in (for example a scheduled job) */
    public static Long idOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AppUserDetails user) {
            return user.getId();
        }
        return null;
    }
}
