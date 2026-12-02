package com.srms.auth.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Keeps users who must set a new password (for example the seeded admin) on the
 * change-password page until they have done it. Sign out and static files stay available.
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    public static final String CHANGE_PASSWORD_PATH = "/account/password";

    private static final List<String> ALLOWED_PATHS =
            List.of(CHANGE_PASSWORD_PATH, "/logout", "/error", "/favicon.ico");
    private static final List<String> ALLOWED_PREFIXES = List.of("/css/", "/js/", "/img/");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.getPrincipal() instanceof AppUserDetails user
                && user.isPasswordChangeRequired()
                && !isAllowed(request)) {
            response.sendRedirect(request.getContextPath() + CHANGE_PASSWORD_PATH);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isAllowed(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return ALLOWED_PATHS.contains(path) || ALLOWED_PREFIXES.stream().anyMatch(path::startsWith);
    }
}
