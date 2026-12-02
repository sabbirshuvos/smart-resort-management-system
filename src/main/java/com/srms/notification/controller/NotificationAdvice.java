package com.srms.notification.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.srms.auth.security.AppUserDetails;
import com.srms.notification.service.NotificationService;

/** Puts the unread notification count in the model for the bell icon in the dashboard header. */
@ControllerAdvice
public class NotificationAdvice {

    private final NotificationService service;

    public NotificationAdvice(NotificationService service) {
        this.service = service;
    }

    @ModelAttribute
    public void addUnreadCount(@AuthenticationPrincipal AppUserDetails user, Model model) {
        if (user != null) {
            model.addAttribute("unreadNotifications", service.unreadCount(user.getId()));
        }
    }
}
