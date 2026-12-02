package com.srms.notification.entity;

import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "announcements")
public class Announcement extends BaseEntity {

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "body", nullable = false, length = 1500)
    private String body;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "audience", nullable = false, length = 15)
    private AnnouncementAudience audience;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    protected Announcement() {
        // required by JPA
    }

    public Announcement(String title, String body, AnnouncementAudience audience, LocalDate expiresOn, Long createdByUserId) {
        this.title = title;
        this.body = body;
        this.audience = audience;
        this.expiresOn = expiresOn;
        this.createdByUserId = createdByUserId;
    }

    public void update(String title, String body, AnnouncementAudience audience, LocalDate expiresOn) {
        this.title = title;
        this.body = body;
        this.audience = audience;
        this.expiresOn = expiresOn;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public AnnouncementAudience getAudience() {
        return audience;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
