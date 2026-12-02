package com.srms.notification.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.common.exception.ResourceNotFoundException;
import com.srms.notification.dto.NotificationView;
import com.srms.notification.entity.Notification;
import com.srms.notification.repository.NotificationRepository;
import com.srms.user.entity.RoleName;
import com.srms.user.repository.UserRepository;

/** Creates and reads in-app notifications. Every list and count is limited to the signed-in user. */
@Service
public class NotificationService {

    public static final int PAGE_SIZE = 20;

    private final NotificationRepository repository;
    private final UserRepository userRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, UserRepository userRepository, Clock clock) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public void notifyUser(Long userId, String title, String message, String link) {
        if (userId != null) {
            repository.save(new Notification(userId, title, message, safeLink(link)));
        }
    }

    @Transactional
    public void notifyRole(RoleName role, String title, String message, String link) {
        notifyUsers(userRepository.findEnabledIdsByRoleName(role.name()), title, message, link);
    }

    @Transactional
    public void notifyRoles(Collection<RoleName> roles, String title, String message, String link) {
        roles.forEach(role -> notifyRole(role, title, message, link));
    }

    @Transactional
    public void notifyUsers(Collection<Long> userIds, String title, String message, String link) {
        userIds.forEach(id -> notifyUser(id, title, message, link));
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional(readOnly = true)
    public Page<NotificationView> list(Long userId, int page) {
        return repository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(n -> new NotificationView(n.getId(), n.getTitle(), n.getMessage(), n.getLink(),
                        n.getReadAt() != null, n.getCreatedAt()));
    }

    /** Marks one notification as read and returns where it points (or null). Other users' notifications are 404. */
    @Transactional
    public String open(Long userId, Long notificationId) {
        Notification notification = repository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        notification.markRead(LocalDateTime.now(clock));
        return notification.getLink();
    }

    @Transactional
    public int markAllRead(Long userId) {
        return repository.markAllRead(userId, LocalDateTime.now(clock));
    }

    /** Only internal paths are stored, so a notification can never send someone to another site. */
    static String safeLink(String link) {
        if (link == null || link.isBlank() || !link.startsWith("/") || link.startsWith("//")) {
            return null;
        }
        return link.length() > 200 ? null : link;
    }
}
