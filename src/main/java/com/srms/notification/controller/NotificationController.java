package com.srms.notification.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.srms.auth.security.AppUserDetails;
import com.srms.common.web.PageNav;
import com.srms.notification.dto.NotificationView;
import com.srms.notification.service.NotificationService;

/** The signed-in user's own notifications (any role). */
@Controller
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/notifications")
    public String list(@AuthenticationPrincipal AppUserDetails user, @RequestParam(defaultValue = "0") int page, Model model) {
        Page<NotificationView> notifications = service.list(user.getId(), page);
        model.addAttribute("notifications", notifications);
        model.addAttribute("pageNav", PageNav.of(notifications, p -> "/notifications?page=" + p));
        return "notifications/list";
    }

    @PostMapping("/notifications/{id}/open")
    public String open(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        String link = service.open(user.getId(), id);
        return "redirect:" + (link == null ? "/notifications" : link);
    }

    @PostMapping("/notifications/read-all")
    public String readAll(@AuthenticationPrincipal AppUserDetails user) {
        service.markAllRead(user.getId());
        return "redirect:/notifications";
    }
}
