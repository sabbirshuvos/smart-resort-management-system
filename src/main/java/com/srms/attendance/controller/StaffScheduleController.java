package com.srms.attendance.controller;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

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

import com.srms.attendance.dto.AttendanceView;
import com.srms.attendance.dto.LeaveView;
import com.srms.attendance.dto.ShiftForm;
import com.srms.attendance.dto.ShiftView;
import com.srms.attendance.entity.LeaveStatus;
import com.srms.attendance.service.AttendanceService;
import com.srms.attendance.service.LeaveService;
import com.srms.attendance.service.ShiftService;
import com.srms.auth.security.AppUserDetails;
import com.srms.common.web.DateRange;
import com.srms.common.web.Forms;
import com.srms.common.web.PageNav;
import com.srms.employee.dto.EmployeeView;
import com.srms.employee.service.EmployeeService;
import com.srms.user.entity.RoleName;

import jakarta.validation.Valid;

/**
 * Shifts, attendance overview and leave decisions for Admin ({@code /admin/...}) and Manager ({@code /manager/...}).
 * One controller serves both, because the rules are identical except for the scope: an Admin sees everybody,
 * a Manager only their own department. The URL prefix is protected by SecurityConfig.
 */
@Controller
public class StaffScheduleController {

    private final ShiftService shiftService;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final EmployeeService employeeService;
    private final Clock clock;

    public StaffScheduleController(ShiftService shiftService, AttendanceService attendanceService, LeaveService leaveService,
                                   EmployeeService employeeService, Clock clock) {
        this.shiftService = shiftService;
        this.attendanceService = attendanceService;
        this.leaveService = leaveService;
        this.employeeService = employeeService;
        this.clock = clock;
    }

    static String base(AppUserDetails user) {
        return user.getRoleName() == RoleName.ADMIN ? "/admin" : "/manager";
    }

    // ------------------------------------------------------------------ shifts

    @GetMapping({"/admin/shifts", "/manager/shifts"})
    public String shifts(@AuthenticationPrincipal AppUserDetails user,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Model model) {
        Long scope = employeeService.scopeDepartment(user.getId(), user.getRoleName());
        DateRange range = DateRange.resolve(from, to, DateRange.thisWeek(LocalDate.now(clock)), 31);
        List<ShiftView> shifts = shiftService.list(range.from(), range.to(), scope);
        List<LeaveView> leaves = leaveService.approvedInRange(range.from(), range.to(), scope);

        Map<LocalDate, List<ShiftView>> byDate = shifts.stream()
                .collect(Collectors.groupingBy(ShiftView::date, TreeMap::new, Collectors.toList()));
        model.addAttribute("range", range);
        model.addAttribute("days", range.days());
        model.addAttribute("byDate", byDate);
        model.addAttribute("leaves", leaves);
        model.addAttribute("prevFrom", range.from().minusDays(range.length()));
        model.addAttribute("prevTo", range.to().minusDays(range.length()));
        model.addAttribute("nextFrom", range.from().plusDays(range.length()));
        model.addAttribute("nextTo", range.to().plusDays(range.length()));
        model.addAttribute("employees", assignable(user, scope));
        ShiftForm form = new ShiftForm();
        form.setShiftDate(LocalDate.now(clock));
        model.addAttribute("form", form);
        model.addAttribute("base", base(user));
        return "staff/shifts";
    }

    @PostMapping({"/admin/shifts", "/manager/shifts"})
    public String createShift(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") ShiftForm form,
                              BindingResult binding, RedirectAttributes redirect) {
        String error = Forms.firstError(binding);
        if (error != null) {
            redirect.addFlashAttribute("errorMessage", error);
        } else {
            shiftService.schedule(user.getId(), user.getRoleName(), form);
            redirect.addFlashAttribute("successMessage", "Shift scheduled.");
        }
        return "redirect:" + base(user) + "/shifts?from=" + form.getShiftDate() + "&to=" + form.getShiftDate().plusDays(6);
    }

    @PostMapping({"/admin/shifts/{id}/cancel", "/manager/shifts/{id}/cancel"})
    public String cancelShift(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        shiftService.cancel(user.getId(), user.getRoleName(), id);
        redirect.addFlashAttribute("successMessage", "Shift cancelled.");
        return "redirect:" + base(user) + "/shifts";
    }

    // ------------------------------------------------------------------ attendance overview

    @GetMapping({"/admin/attendance", "/manager/attendance"})
    public String attendance(@AuthenticationPrincipal AppUserDetails user,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             Model model) {
        Long scope = employeeService.scopeDepartment(user.getId(), user.getRoleName());
        LocalDate today = LocalDate.now(clock);
        DateRange range = DateRange.resolve(from, to, new DateRange(today.minusDays(6), today), 92);
        List<AttendanceView> records = attendanceService.list(range.from(), range.to(), scope);
        model.addAttribute("range", range);
        model.addAttribute("records", records);
        model.addAttribute("lateCount", records.stream().filter(r -> r.status().name().equals("LATE")).count());
        model.addAttribute("base", base(user));
        return "staff/attendance";
    }

    // ------------------------------------------------------------------ leave decisions

    @GetMapping({"/admin/leave", "/manager/leave"})
    public String leave(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) LeaveStatus status,
                        @RequestParam(defaultValue = "0") int page, Model model) {
        Long scope = employeeService.scopeDepartment(user.getId(), user.getRoleName());
        var requests = leaveService.search(scope, status, page);
        model.addAttribute("requests", requests);
        model.addAttribute("statuses", LeaveStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("base", base(user));
        model.addAttribute("pageNav", PageNav.of(requests, p -> base(user) + "/leave?page=" + p
                + (status == null ? "" : "&status=" + status)));
        return "staff/leave";
    }

    @PostMapping({"/admin/leave/{id}/approve", "/manager/leave/{id}/approve"})
    public String approve(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id,
                          @RequestParam(required = false) String note, RedirectAttributes redirect) {
        leaveService.decide(user.getId(), user.getRoleName(), id, true, note);
        redirect.addFlashAttribute("successMessage", "Leave approved. The employee's shifts in that period were removed.");
        return "redirect:" + base(user) + "/leave";
    }

    @PostMapping({"/admin/leave/{id}/reject", "/manager/leave/{id}/reject"})
    public String reject(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id,
                         @RequestParam(required = false) String note, RedirectAttributes redirect) {
        leaveService.decide(user.getId(), user.getRoleName(), id, false, note);
        redirect.addFlashAttribute("successMessage", "Leave request declined.");
        return "redirect:" + base(user) + "/leave";
    }

    private List<EmployeeView> assignable(AppUserDetails user, Long scope) {
        if (user.getRoleName() == RoleName.ADMIN) {
            return employeeService.activeStaff();
        }
        return scope == null || scope.equals(EmployeeService.NO_DEPARTMENT) ? List.of()
                : employeeService.departmentStaff(scope).stream().filter(EmployeeView::enabled).toList();
    }
}
