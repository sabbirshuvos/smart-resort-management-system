package com.srms.auth.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.srms.auth.service.LoginAttemptService;
import com.srms.booking.dto.BookingIntent;
import com.srms.user.entity.RoleName;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * After login, sends the user to the dashboard of their role (or to the change-password page
 * when a new password is required). The target is chosen from the role only, never from a
 * request parameter, so it cannot be used for open redirects.
 */
@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(LoginSuccessHandler.class);

    private final LoginAttemptService loginAttemptService;

    public LoginSuccessHandler(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        AppUserDetails user = (AppUserDetails) authentication.getPrincipal();
        loginAttemptService.recordSuccess(user.getUsername());
        log.info("Login success: userId={}, role={}", user.getId(), user.getRoleName());

        // A guest who clicked "Book now" while signed out continues where they left off.
        HttpSession session = request.getSession(false);
        Object intent = session == null ? null : session.getAttribute(BookingIntent.SESSION_KEY);
        if (session != null) {
            session.removeAttribute(BookingIntent.SESSION_KEY);
        }
        if (intent instanceof BookingIntent bookingIntent
                && !user.isPasswordChangeRequired()
                && user.getRoleName() == RoleName.GUEST) {
            response.sendRedirect(request.getContextPath() + bookingIntent.targetPath());
            return;
        }

        String target = user.isPasswordChangeRequired()
                ? PasswordChangeRequiredFilter.CHANGE_PASSWORD_PATH
                : user.getRoleName().getDashboardPath();
        response.sendRedirect(request.getContextPath() + target);
    }
}
