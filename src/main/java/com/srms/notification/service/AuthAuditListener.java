package com.srms.notification.service;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import com.srms.auth.security.AppUserDetails;

/** Writes sign-ins and failed sign-ins to the audit log (the password is never recorded). */
@Component
public class AuthAuditListener {

    private final AuditService auditService;

    public AuthAuditListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        if (event.getAuthentication().getPrincipal() instanceof AppUserDetails user) {
            auditService.logAs(user.getId(), user.getUsername(), "LOGIN_SUCCESS", "Role " + user.getRoleName());
        }
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        String name = event.getAuthentication().getName();
        auditService.logAs(null, name, "LOGIN_FAILURE", event.getException().getClass().getSimpleName());
    }
}
