package com.srms.attendance.controller;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.attendance.dto.LeaveForm;
import com.srms.attendance.entity.LeaveType;
import com.srms.attendance.service.AttendanceService;
import com.srms.attendance.service.LeaveService;
import com.srms.attendance.service.ShiftService;
import com.srms.auth.security.AppUserDetails;
import com.srms.common.web.DateRange;
import com.srms.common.web.Forms;
import com.srms.user.entity.RoleName;

import jakarta.validation.Valid;

/**
 * "My schedule / attendance / leave" for the signed-in staff member. Employees use {@code /employee/...},
 * managers (who are staff too) use {@code /manager/my-...}. Everything is limited to the signed-in person.
 */
@Controller
public class MyWorkController {

    private final ShiftService shiftService;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final Clock clock;

    public MyWorkController(ShiftService shiftService, AttendanceService attendanceService, LeaveService leaveService, Clock clock) {
        this.shiftService = shiftService;
        this.attendanceService = attendanceService;
        this.leaveService = leaveService;
        this.clock = clock;
    }

    private static String prefix(AppUserDetails user, String employeePath, String managerPath) {
        return user.getRoleName() == RoleName.MANAGER ? managerPath : employeePath;
    }

    @GetMapping({"/employee/schedule", "/manager/my-schedule"})
    public String schedule(@AuthenticationPrincipal AppUserDetails user,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           Model model) {
        DateRange range = DateRange.resolve(from, to, DateRange.thisWeek(LocalDate.now(clock)), 31);
        model.addAttribute("range", range);
        model.addAttribute("shifts", shiftService.forEmployeeUser(user.getId(), range.from(), range.to()));
        model.addAttribute("leaves", leaveService.forUser(user.getId()).stream()
                .filter(l -> l.status().name().equals("APPROVED")
                        && !l.start().isAfter(range.to()) && !l.end().isBefore(range.from())).toList());
        model.addAttribute("self", prefix(user, "/employee/schedule", "/manager/my-schedule"));
        model.addAttribute("prevFrom", range.from().minusDays(range.length()));
        model.addAttribute("prevTo", range.to().minusDays(range.length()));
        model.addAttribute("nextFrom", range.from().plusDays(range.length()));
        model.addAttribute("nextTo", range.to().plusDays(range.length()));
        return "staff/my-schedule";
    }

    @GetMapping({"/employee/attendance", "/manager/my-attendance"})
    public String attendance(@AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("today", attendanceService.today(user.getId()).orElse(null));
        model.addAttribute("history", attendanceService.recentForUser(user.getId(), 30));
        model.addAttribute("self", prefix(user, "/employee/attendance", "/manager/my-attendance"));
        return "staff/my-attendance";
    }

    @PostMapping({"/employee/attendance/check-in", "/manager/my-attendance/check-in"})
    public String checkIn(@AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        attendanceService.checkIn(user.getId());
        redirect.addFlashAttribute("successMessage", "You are checked in. Have a good shift!");
        return "redirect:" + prefix(user, "/employee/attendance", "/manager/my-attendance");
    }

    @PostMapping({"/employee/attendance/check-out", "/manager/my-attendance/check-out"})
    public String checkOut(@AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        attendanceService.checkOut(user.getId());
        redirect.addFlashAttribute("successMessage", "You are checked out. See you next time!");
        return "redirect:" + prefix(user, "/employee/attendance", "/manager/my-attendance");
    }

    @GetMapping({"/employee/leave", "/manager/my-leave"})
    public String leave(@AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("requests", leaveService.forUser(user.getId()));
        model.addAttribute("form", new LeaveForm());
        model.addAttribute("types", LeaveType.values());
        model.addAttribute("self", prefix(user, "/employee/leave", "/manager/my-leave"));
        model.addAttribute("today", LocalDate.now(clock));
        return "staff/my-leave";
    }

    @PostMapping({"/employee/leave", "/manager/my-leave"})
    public String requestLeave(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") LeaveForm form,
                               BindingResult binding, RedirectAttributes redirect) {
        String error = Forms.firstError(binding);
        if (error != null) {
            redirect.addFlashAttribute("errorMessage", error);
        } else {
            leaveService.request(user.getId(), form);
            redirect.addFlashAttribute("successMessage", "Leave request sent for approval.");
        }
        return "redirect:" + prefix(user, "/employee/leave", "/manager/my-leave");
    }

    @PostMapping({"/employee/leave/{id}/cancel", "/manager/my-leave/{id}/cancel"})
    public String cancelLeave(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        leaveService.cancelOwn(user.getId(), id);
        redirect.addFlashAttribute("successMessage", "Leave request withdrawn.");
        return "redirect:" + prefix(user, "/employee/leave", "/manager/my-leave");
    }
}
