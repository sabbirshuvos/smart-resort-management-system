package com.srms.attendance.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.attendance.dto.LeaveForm;
import com.srms.attendance.dto.LeaveView;
import com.srms.attendance.entity.LeaveRequest;
import com.srms.attendance.entity.LeaveStatus;
import com.srms.attendance.repository.LeaveRepository;
import com.srms.attendance.repository.ShiftRepository;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.employee.entity.Employee;
import com.srms.employee.service.EmployeeService;
import com.srms.notification.service.AuditService;
import com.srms.notification.service.NotificationService;
import com.srms.user.entity.RoleName;

/**
 * Leave requests. Employees ask their department manager; managers ask the admin. Approval cancels the
 * employee's shifts inside the leave period, so the schedule always matches approved leave.
 */
@Service
public class LeaveService {

    public static final int PAGE_SIZE = 15;
    static final int MAX_DAYS = 60;

    private final LeaveRepository leaves;
    private final ShiftRepository shifts;
    private final EmployeeService employeeService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    public LeaveService(LeaveRepository leaves, ShiftRepository shifts, EmployeeService employeeService,
                        NotificationService notifications, AuditService audit, Clock clock) {
        this.leaves = leaves;
        this.shifts = shifts;
        this.employeeService = employeeService;
        this.notifications = notifications;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Long request(Long userId, LeaveForm form) {
        Employee employee = employeeService.requireByUserId(userId);
        LocalDate today = LocalDate.now(clock);
        if (form.getStartDate().isBefore(today)) {
            throw new BusinessRuleException("Leave can't start in the past.");
        }
        if (form.getEndDate().isBefore(form.getStartDate())) {
            throw new BusinessRuleException("The last day can't be before the first day.");
        }
        int days = (int) ChronoUnit.DAYS.between(form.getStartDate(), form.getEndDate()) + 1;
        if (days > MAX_DAYS) {
            throw new BusinessRuleException("A single request can cover at most " + MAX_DAYS + " days.");
        }
        if (leaves.existsOverlap(employee.getId(), EnumSet.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                form.getStartDate(), form.getEndDate())) {
            throw new BusinessRuleException("You already have a leave request for some of these days.");
        }
        LeaveRequest leave = leaves.save(new LeaveRequest(employee, form.getLeaveType(), form.getStartDate(),
                form.getEndDate(), days, form.getReason().trim()));

        String what = employee.getFullName() + " requested " + days + " day(s) of leave from " + form.getStartDate();
        if (employee.isManager()) {
            notifications.notifyRole(RoleName.ADMIN, "Leave request", what, "/admin/leave");
        } else {
            if (employee.getDepartment() != null && employee.getDepartment().getManager() != null) {
                notifications.notifyUser(employee.getDepartment().getManager().getUser().getId(), "Leave request", what, "/manager/leave");
            }
            notifications.notifyRole(RoleName.ADMIN, "Leave request", what, "/admin/leave");
        }
        audit.log("LEAVE_REQUESTED", "Leave", leave.getId(), employee.getEmployeeCode() + " " + form.getStartDate() + " to " + form.getEndDate());
        return leave.getId();
    }

    @Transactional
    public void cancelOwn(Long userId, Long leaveId) {
        LeaveRequest leave = leaves.findByIdAndEmployee_User_Id(leaveId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessRuleException("Only pending requests can be withdrawn.");
        }
        leave.cancel();
        audit.log("LEAVE_WITHDRAWN", "Leave", leaveId, leave.getEmployee().getEmployeeCode());
    }

    /**
     * Admin may decide any request. A manager may decide requests of employees in their own department,
     * but never their own and never another manager's.
     */
    @Transactional
    public void decide(Long actorUserId, RoleName actorRole, Long leaveId, boolean approve, String note) {
        LeaveRequest leave = leaves.findById(leaveId).orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        Employee target = leave.getEmployee();
        if (actorRole == RoleName.MANAGER) {
            employeeService.requireManaged(actorUserId, target.getId());
            if (target.isManager()) {
                throw new BusinessRuleException("Leave requests from managers are decided by an administrator.");
            }
        } else if (actorRole != RoleName.ADMIN) {
            throw new ResourceNotFoundException("Leave request not found.");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessRuleException("This request was already decided.");
        }
        if (!approve && (note == null || note.isBlank())) {
            throw new BusinessRuleException("Enter a reason for declining the request.");
        }
        leave.decide(approve ? LeaveStatus.APPROVED : LeaveStatus.REJECTED, actorUserId,
                note == null || note.isBlank() ? null : note.trim(), LocalDateTime.now(clock));

        int cancelled = 0;
        if (approve) {
            cancelled = shifts.cancelInRange(target.getId(), leave.getStartDate(), leave.getEndDate());
        }
        notifications.notifyUser(target.getUser().getId(), approve ? "Leave approved" : "Leave declined",
                leave.getStartDate() + " to " + leave.getEndDate() + (approve ? (cancelled > 0 ? " (" + cancelled + " shift(s) removed)" : "")
                        : (leave.getDecisionNote() == null ? "" : ": " + leave.getDecisionNote())),
                target.isManager() ? "/manager/my-leave" : "/employee/leave");
        audit.log(approve ? "LEAVE_APPROVED" : "LEAVE_REJECTED", "Leave", leaveId, target.getEmployeeCode());
    }

    @Transactional(readOnly = true)
    public List<LeaveView> forUser(Long userId) {
        Employee employee = employeeService.requireByUserId(userId);
        return leaves.findByEmployee_IdOrderByStartDateDescIdDesc(employee.getId()).stream().map(LeaveService::toView).toList();
    }

    /** Requests the actor may see. scopeDepartmentId null means everybody (Admin). */
    @Transactional(readOnly = true)
    public Page<LeaveView> search(Long scopeDepartmentId, LeaveStatus status, int page) {
        Specification<LeaveRequest> spec = (root, q, cb) -> cb.conjunction();
        if (scopeDepartmentId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("employee").get("department").get("id"), scopeDepartmentId));
        }
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        return leaves.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")))).map(LeaveService::toView);
    }

    @Transactional(readOnly = true)
    public List<LeaveView> approvedInRange(LocalDate from, LocalDate to, Long scopeDepartmentId) {
        return leaves.findApprovedInRange(from, to, scopeDepartmentId).stream().map(LeaveService::toView).toList();
    }

    @Transactional(readOnly = true)
    public long pendingCount() {
        return leaves.countByStatus(LeaveStatus.PENDING);
    }

    static LeaveView toView(LeaveRequest l) {
        Employee e = l.getEmployee();
        return new LeaveView(l.getId(), e.getId(), e.getFullName(), e.getEmployeeCode(),
                e.getDepartment() == null ? null : e.getDepartment().getName(), e.isManager(), l.getLeaveType(),
                l.getStartDate(), l.getEndDate(), l.getDays(), l.getReason(), l.getStatus(), l.getDecisionNote(),
                l.getDecidedAt(), l.getCreatedAt());
    }
}
