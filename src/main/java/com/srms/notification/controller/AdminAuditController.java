package com.srms.notification.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.common.web.PageNav;
import com.srms.notification.entity.AuditLog;
import com.srms.notification.service.AuditService;

/** Admin: activity monitoring. */
@Controller
public class AdminAuditController {

    private final AuditService auditService;

    public AdminAuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/admin/audit-logs")
    public String list(@RequestParam(required = false) String action,
                       @RequestParam(required = false) String actor,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<AuditLog> logs = auditService.search(action, actor, from, to, page);
        model.addAttribute("logs", logs);
        model.addAttribute("actions", auditService.actions());
        model.addAttribute("action", action);
        model.addAttribute("actor", actor);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("pageNav", PageNav.of(logs, p -> {
            UriComponentsBuilder b = UriComponentsBuilder.fromPath("/admin/audit-logs").queryParam("page", p);
            if (action != null && !action.isBlank()) {
                b.queryParam("action", action);
            }
            if (actor != null && !actor.isBlank()) {
                b.queryParam("actor", actor);
            }
            if (from != null) {
                b.queryParam("from", from);
            }
            if (to != null) {
                b.queryParam("to", to);
            }
            return b.build().encode().toUriString();
        }));
        return "admin/audit/list";
    }
}
