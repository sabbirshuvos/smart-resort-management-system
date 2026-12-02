package com.srms.notification.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.notification.dto.AnnouncementForm;
import com.srms.notification.entity.Announcement;
import com.srms.notification.repository.AnnouncementRepository;
import com.srms.notification.entity.AnnouncementAudience;
import com.srms.user.entity.RoleName;

@Service
public class AnnouncementService {

    private final AnnouncementRepository repository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;

    public AnnouncementService(AnnouncementRepository repository, NotificationService notificationService,
                               AuditService auditService, Clock clock) {
        this.repository = repository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Announcement> currentFor(RoleName role) {
        return repository.findCurrent(LocalDate.now(clock), AnnouncementAudience.visibleTo(role));
    }

    @Transactional(readOnly = true)
    public List<Announcement> all() {
        return repository.findAllByOrderByCreatedAtDescIdDesc();
    }

    @Transactional(readOnly = true)
    public Announcement get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Announcement not found."));
    }

    @Transactional
    public Long create(AnnouncementForm form, Long adminUserId) {
        validate(form);
        Announcement announcement = repository.save(new Announcement(form.getTitle().trim(), form.getBody().trim(),
                form.getAudience(), form.getExpiresOn(), adminUserId));
        notificationService.notifyRoles(form.getAudience().roles(), "Announcement: " + announcement.getTitle(),
                shorten(announcement.getBody()), null);
        auditService.log("ANNOUNCEMENT_CREATED", "Announcement", announcement.getId(), announcement.getTitle());
        return announcement.getId();
    }

    @Transactional
    public void update(Long id, AnnouncementForm form) {
        validate(form);
        get(id).update(form.getTitle().trim(), form.getBody().trim(), form.getAudience(), form.getExpiresOn());
        auditService.log("ANNOUNCEMENT_UPDATED", "Announcement", id, form.getTitle());
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        get(id).setActive(active);
        auditService.log(active ? "ANNOUNCEMENT_PUBLISHED" : "ANNOUNCEMENT_HIDDEN", "Announcement", id, null);
    }

    private void validate(AnnouncementForm form) {
        if (form.getExpiresOn() != null && form.getExpiresOn().isBefore(LocalDate.now(clock))) {
            throw new BusinessRuleException("The expiry date can't be in the past.");
        }
    }

    private static String shorten(String text) {
        return text.length() <= 200 ? text : text.substring(0, 197) + "...";
    }
}
