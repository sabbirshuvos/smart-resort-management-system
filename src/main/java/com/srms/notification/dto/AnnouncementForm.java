package com.srms.notification.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.srms.notification.entity.AnnouncementAudience;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AnnouncementForm {

    @NotBlank(message = "Enter a title.")
    @Size(max = 120, message = "Keep the title under 120 characters.")
    private String title;

    @NotBlank(message = "Write the announcement.")
    @Size(max = 1500, message = "Keep the text under 1,500 characters.")
    private String body;

    @NotNull(message = "Choose who should see it.")
    private AnnouncementAudience audience = AnnouncementAudience.ALL;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiresOn;

    public static AnnouncementForm from(com.srms.notification.entity.Announcement a) {
        AnnouncementForm form = new AnnouncementForm();
        form.title = a.getTitle();
        form.body = a.getBody();
        form.audience = a.getAudience();
        form.expiresOn = a.getExpiresOn();
        return form;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public AnnouncementAudience getAudience() {
        return audience;
    }

    public void setAudience(AnnouncementAudience audience) {
        this.audience = audience;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }
}
