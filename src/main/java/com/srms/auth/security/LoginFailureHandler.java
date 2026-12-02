package com.srms.auth.security;

import java.io.IOException;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.srms.auth.service.LoginAttemptService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Counts wrong passwords and chooses the message. Every failure except a lockout
 * shows the same generic message, so the page never reveals whether an email exists.
 */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final LoginAttemptService loginAttemptService;

    public LoginFailureHandler(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String target = "/login?error";

        if (exception instanceof LockedException) {
            target = "/login?locked";
        } else if (exception instanceof BadCredentialsException) {
            String email = request.getParameter("email");
            if (loginAttemptService.recordFailure(email)) {
                target = "/login?locked";
            }
        }
        response.sendRedirect(request.getContextPath() + target);
    }
}
