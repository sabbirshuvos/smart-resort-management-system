package com.srms.notification.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.srms.auth.security.AppUserDetails;
import com.srms.notification.entity.AuditLog;
import com.srms.notification.repository.AuditLogRepository;

/**
 * Records who did what. Details must never contain passwords, tokens or payment data.
 * The actor is taken from the current security context.
 */
@Service
public class AuditService {

    private static final int MAX_DETAILS = 500;

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void log(String action, String entityType, Long entityId, String details) {
        Long actorId = null;
        String actorEmail = null;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            if (authentication.getPrincipal() instanceof AppUserDetails user) {
                actorId = user.getId();
                actorEmail = user.getUsername();
            } else if (!"anonymousUser".equals(authentication.getName())) {
                actorEmail = authentication.getName();
            }
        }
        record(actorId, actorEmail, action, entityType, entityId, details);
    }

    /** For events where nobody is signed in yet (login success and failure). */
    @Transactional
    public void logAs(Long actorId, String actorEmail, String action, String details) {
        record(actorId, actorEmail, action, null, null, details);
    }

    private void record(Long actorId, String actorEmail, String action, String entityType, Long entityId, String details) {
        String safeDetails = details == null ? null : details.substring(0, Math.min(details.length(), MAX_DETAILS));
        String safeEmail = actorEmail == null ? null : actorEmail.substring(0, Math.min(actorEmail.length(), 190));
        repository.save(new AuditLog(actorId, safeEmail, action, entityType, entityId, safeDetails, currentIp()));
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(String action, String actor, LocalDate from, LocalDate to, int page) {
        String actionFilter = action == null ? "" : action.trim();
        String actorPattern = "%" + (actor == null ? "" : actor.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "").replace("%", "").replace("_", "")) + "%";
        LocalDateTime start = (from == null ? LocalDate.of(2000, 1, 1) : from).atStartOfDay();
        LocalDateTime end = (to == null ? LocalDate.of(2999, 1, 1) : to.plusDays(1)).atStartOfDay();
        return repository.search(actionFilter, actorPattern, start, end, PageRequest.of(Math.max(page, 0), 25));
    }

    @Transactional(readOnly = true)
    public java.util.List<String> actions() {
        return repository.findActions();
    }

    @Transactional(readOnly = true)
    public java.util.List<AuditLog> recent() {
        return repository.findTop10ByOrderByCreatedAtDescIdDesc();
    }

    private static String currentIp() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest().getRemoteAddr();
        }
        return null;
    }
}
