package com.srms.attendance.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.attendance.dto.ShiftForm;
import com.srms.attendance.dto.ShiftView;
import com.srms.attendance.entity.Shift;
import com.srms.attendance.entity.ShiftStatus;
import com.srms.attendance.repository.LeaveRepository;
import com.srms.attendance.repository.ShiftRepository;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.employee.entity.Employee;
import com.srms.employee.service.EmployeeService;
import com.srms.notification.service.AuditService;
import com.srms.notification.service.NotificationService;
import com.srms.user.entity.RoleName;

/** Shift scheduling. Admins schedule anyone, managers only people in their own department. */
@Service
public class ShiftService {

    private final ShiftRepository shifts;
    private final LeaveRepository leaves;
    private final EmployeeService employeeService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    public ShiftService(ShiftRepository shifts, LeaveRepository leaves, EmployeeService employeeService,
                        NotificationService notifications, AuditService audit, Clock clock) {
        this.shifts = shifts;
        this.leaves = leaves;
        this.employeeService = employeeService;
        this.notifications = notifications;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Long schedule(Long actorUserId, RoleName actorRole, ShiftForm form) {
        Employee employee = employeeService.requireAccessible(actorUserId, actorRole, form.getEmployeeId());
        if (!employee.getUser().isEnabled()) {
            throw new BusinessRuleException("This employee's account is disabled.");
        }
        if (form.getShiftDate().isBefore(LocalDate.now(clock))) {
            throw new BusinessRuleException("A shift can't be scheduled in the past.");
        }
        if (!form.getEndTime().isAfter(form.getStartTime())) {
            throw new BusinessRuleException("The shift must end after it starts.");
        }
        if (leaves.isOnApprovedLeave(employee.getId(), form.getShiftDate())) {
            throw new BusinessRuleException(employee.getFullName() + " is on approved leave on that day.");
        }
        boolean overlap = shifts.findByEmployee_IdAndShiftDateAndStatus(employee.getId(), form.getShiftDate(), ShiftStatus.SCHEDULED)
                .stream().anyMatch(s -> form.getStartTime().isBefore(s.getEndTime()) && form.getEndTime().isAfter(s.getStartTime()));
        if (overlap) {
            throw new BusinessRuleException(employee.getFullName() + " already has a shift that overlaps this time.");
        }
        String notes = form.getNotes() == null || form.getNotes().isBlank() ? null : form.getNotes().trim();
        Shift shift = shifts.save(new Shift(employee, form.getShiftDate(), form.getStartTime(), form.getEndTime(),
                form.getLabel().trim(), notes, actorUserId));
        notifications.notifyUser(employee.getUser().getId(), "New shift",
                form.getLabel().trim() + " on " + form.getShiftDate() + " " + form.getStartTime() + "-" + form.getEndTime(),
                employee.isManager() ? "/manager/my-schedule" : "/employee/schedule");
        audit.log("SHIFT_SCHEDULED", "Shift", shift.getId(), employee.getEmployeeCode() + " " + form.getShiftDate());
        return shift.getId();
    }

    @Transactional
    public void cancel(Long actorUserId, RoleName actorRole, Long shiftId) {
        Shift shift = shifts.findById(shiftId).orElseThrow(() -> new ResourceNotFoundException("Shift not found."));
        employeeService.requireAccessible(actorUserId, actorRole, shift.getEmployee().getId());
        if (shift.getStatus() == ShiftStatus.CANCELLED) {
            return;
        }
        shift.cancel(null);
        notifications.notifyUser(shift.getEmployee().getUser().getId(), "Shift cancelled",
                shift.getLabel() + " on " + shift.getShiftDate() + " was cancelled.",
                shift.getEmployee().isManager() ? "/manager/my-schedule" : "/employee/schedule");
        audit.log("SHIFT_CANCELLED", "Shift", shiftId, shift.getEmployee().getEmployeeCode());
    }

    /** Scheduled shifts between two dates. scopeDepartmentId null means everybody (Admin). */
    @Transactional(readOnly = true)
    public List<ShiftView> list(LocalDate from, LocalDate to, Long scopeDepartmentId) {
        return shifts.findInRange(from, to, ShiftStatus.SCHEDULED, scopeDepartmentId).stream().map(ShiftService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<ShiftView> forEmployeeUser(Long userId, LocalDate from, LocalDate to) {
        Employee employee = employeeService.requireByUserId(userId);
        return shifts.findByEmployee_IdAndShiftDateBetweenAndStatusOrderByShiftDateAscStartTimeAsc(employee.getId(), from, to,
                ShiftStatus.SCHEDULED).stream().map(ShiftService::toView).toList();
    }

    static ShiftView toView(Shift s) {
        Employee e = s.getEmployee();
        return new ShiftView(s.getId(), e.getId(), e.getFullName(), e.getEmployeeCode(),
                e.getDepartment() == null ? null : e.getDepartment().getName(), s.getShiftDate(), s.getStartTime(),
                s.getEndTime(), s.getLabel(), s.getNotes(), s.getStatus());
    }
}
