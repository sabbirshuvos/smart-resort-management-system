package com.srms.report.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.srms.auth.security.AppUserDetails;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.web.DateRange;
import com.srms.report.service.ReportService;
import com.srms.user.entity.RoleName;

/** Reports for Admin (whole resort) and Manager (own department). Access by URL prefix in SecurityConfig. */
@Controller
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/admin/reports")
    public String admin(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        DateRange range = reports.range(from, to);
        model.addAttribute("report", reports.admin(range));
        model.addAttribute("from", range.from());
        model.addAttribute("to", range.to());
        return "reports/admin";
    }

    @GetMapping("/manager/reports")
    public String manager(@AuthenticationPrincipal AppUserDetails user,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        DateRange range = reports.range(from, to);
        model.addAttribute("report", reports.manager(user.getId(), range));
        model.addAttribute("from", range.from());
        model.addAttribute("to", range.to());
        return "reports/manager";
    }

    @GetMapping({"/admin/reports/export/{type}", "/manager/reports/export/{type}"})
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal AppUserDetails user, @PathVariable String type,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        DateRange range = reports.range(from, to);
        boolean admin = user.getRoleName() == RoleName.ADMIN;
        String csv = switch (type) {
            case "revenue" -> admin ? reports.revenueCsv(range) : null;
            case "bookings" -> admin ? reports.bookingsCsv(range) : null;
            case "attendance" -> reports.attendanceCsv(user.getId(), user.getRoleName(), range);
            default -> null;
        };
        if (csv == null) {
            throw new ResourceNotFoundException("Report not found.");
        }
        String filename = type + "-" + range.from() + "-to-" + range.to() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
