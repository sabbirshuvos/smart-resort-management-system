package com.srms.common.web;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.srms.config.SiteProperties;

/** Small formatting helpers for templates, available as {@code @ui}. */
@Component("ui")
public class UiHelper {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

    private static final Set<String> SUCCESS = Set.of("CONFIRMED", "COMPLETED", "PAID", "APPROVED", "PUBLISHED",
            "RESOLVED", "PRESENT", "ACTIVE", "AVAILABLE");
    private static final Set<String> WARNING = Set.of("PENDING", "REQUESTED", "PARTIALLY_PAID", "IN_PROGRESS", "LATE",
            "OPEN", "IN_REVIEW", "MEDIUM", "MAINTENANCE");
    private static final Set<String> DANGER = Set.of("REJECTED", "CANCELLED", "ABSENT", "URGENT", "HIGH", "OVERDUE",
            "REFUND", "DISABLED");
    private static final Set<String> INFO = Set.of("CHECKED_IN", "ISSUED", "SCHEDULED", "ASSIGNED", "PAYMENT");

    private final SiteProperties site;

    public UiHelper(SiteProperties site) {
        this.site = site;
    }

    public String money(BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return site.currencySymbol() + " " + format.format(value);
    }

    public String date(LocalDate date) {
        return date == null ? "-" : DATE.format(date);
    }

    public String dateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : DATE_TIME.format(dateTime);
    }

    public String time(LocalTime time) {
        return time == null ? "-" : TIME.format(time);
    }

    /** CSS modifier for a status badge, for example {@code srms-badge--success}. */
    public String badge(Object status) {
        String key = status == null ? "" : status.toString();
        if (SUCCESS.contains(key)) {
            return "srms-badge--success";
        }
        if (WARNING.contains(key)) {
            return "srms-badge--warning";
        }
        if (DANGER.contains(key)) {
            return "srms-badge--danger";
        }
        if (INFO.contains(key)) {
            return "srms-badge--info";
        }
        return "srms-badge--neutral";
    }

    /** CHECKED_IN becomes "Checked in". */
    public String label(Object value) {
        if (value == null) {
            return "-";
        }
        String text = value.toString().replace('_', ' ').toLowerCase(Locale.ROOT);
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public String stars(int rating) {
        int filled = Math.max(0, Math.min(5, rating));
        return "★".repeat(filled) + "☆".repeat(5 - filled);
    }
}
