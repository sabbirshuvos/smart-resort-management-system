package com.srms.common.web;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** A validated from/to date pair for list pages and reports. Bad input falls back to a safe default. */
public record DateRange(LocalDate from, LocalDate to) {

    /** Monday to Sunday of the week containing {@code today}. */
    public static DateRange thisWeek(LocalDate today) {
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new DateRange(monday, monday.plusDays(6));
    }

    /** First day of this month to today's month end. */
    public static DateRange thisMonth(LocalDate today) {
        return new DateRange(today.withDayOfMonth(1), today.with(TemporalAdjusters.lastDayOfMonth()));
    }

    /** Uses the given dates when they make sense (from before or equal to, and at most maxDays long); otherwise the default. */
    public static DateRange resolve(LocalDate from, LocalDate to, DateRange fallback, int maxDays) {
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) + 1 > maxDays) {
            return fallback;
        }
        return new DateRange(from, to);
    }

    public List<LocalDate> days() {
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            days.add(d);
        }
        return days;
    }

    public long length() {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }
}
