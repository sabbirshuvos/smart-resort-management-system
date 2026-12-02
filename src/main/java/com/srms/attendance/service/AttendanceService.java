package com.srms.attendance.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.attendance.dto.AttendanceView;
import com.srms.attendance.entity.AttendanceRecord;
import com.srms.attendance.entity.AttendanceStatus;
import com.srms.attendance.entity.Shift;
import com.srms.attendance.entity.ShiftStatus;
import com.srms.attendance.repository.AttendanceRepository;
import com.srms.attendance.repository.LeaveRepository;
import com.srms.attendance.repository.ShiftRepository;
import com.srms.common.exception.BusinessRuleException;
import com.srms.employee.entity.Employee;
import com.srms.employee.service.EmployeeService;
import com.srms.notification.service.AuditService;

/** Daily check-in and check-out for staff. A check-in after the shift start plus the grace period counts as late. */
@Service
public class AttendanceService {

    static final long GRACE_MINUTES = 15;

    private final AttendanceRepository attendance;
    private final ShiftRepository shifts;
    private final LeaveRepository leaves;
    private final EmployeeService employeeService;
    private final AuditService audit;
    private final Clock clock;

    public AttendanceService(AttendanceRepository attendance, ShiftRepository shifts, LeaveRepository leaves,
                             EmployeeService employeeService, AuditService audit, Clock clock) {
        this.attendance = attendance;
        this.shifts = shifts;
        this.leaves = leaves;
        this.employeeService = employeeService;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void checkIn(Long userId) {
        Employee employee = employeeService.requireByUserId(userId);
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        if (attendance.findByEmployee_IdAndWorkDate(employee.getId(), today).isPresent()) {
            throw new BusinessRuleException("You have already checked in today.");
        }
        if (leaves.isOnApprovedLeave(employee.getId(), today)) {
            throw new BusinessRuleException("You are on approved leave today.");
        }
        AttendanceStatus status = AttendanceStatus.PRESENT;
        Optional<Shift> shift = shifts.findFirstByEmployee_IdAndShiftDateAndStatusOrderByStartTimeAsc(
                employee.getId(), today, ShiftStatus.SCHEDULED);
        if (shift.isPresent() && now.toLocalTime().isAfter(shift.get().getStartTime().plusMinutes(GRACE_MINUTES))) {
            status = AttendanceStatus.LATE;
        }
        AttendanceRecord record = attendance.save(new AttendanceRecord(employee, today, now, status));
        audit.log("ATTENDANCE_CHECK_IN", "Attendance", record.getId(), employee.getEmployeeCode() + " " + status);
    }

    @Transactional
    public void checkOut(Long userId) {
        Employee employee = employeeService.requireByUserId(userId);
        AttendanceRecord record = attendance.findByEmployee_IdAndWorkDate(employee.getId(), LocalDate.now(clock))
                .orElseThrow(() -> new BusinessRuleException("You have not checked in today."));
        if (record.getCheckOutAt() != null) {
            throw new BusinessRuleException("You have already checked out today.");
        }
        record.checkOut(LocalDateTime.now(clock));
        audit.log("ATTENDANCE_CHECK_OUT", "Attendance", record.getId(), employee.getEmployeeCode());
    }

    @Transactional(readOnly = true)
    public Optional<AttendanceView> today(Long userId) {
        Employee employee = employeeService.requireByUserId(userId);
        return attendance.findByEmployee_IdAndWorkDate(employee.getId(), LocalDate.now(clock)).map(AttendanceService::toView);
    }

    @Transactional(readOnly = true)
    public List<AttendanceView> recentForUser(Long userId, int limit) {
        Employee employee = employeeService.requireByUserId(userId);
        return attendance.findByEmployee_IdOrderByWorkDateDesc(employee.getId(), PageRequest.of(0, limit))
                .stream().map(AttendanceService::toView).toList();
    }

    /** Records in a date range. scopeDepartmentId null means everybody (Admin). */
    @Transactional(readOnly = true)
    public List<AttendanceView> list(LocalDate from, LocalDate to, Long scopeDepartmentId) {
        return attendance.findInRange(from, to, scopeDepartmentId).stream().map(AttendanceService::toView).toList();
    }

    static AttendanceView toView(AttendanceRecord a) {
        Employee e = a.getEmployee();
        return new AttendanceView(a.getId(), e.getId(), e.getFullName(), e.getEmployeeCode(),
                e.getDepartment() == null ? null : e.getDepartment().getName(), a.getWorkDate(), a.getCheckInAt(),
                a.getCheckOutAt(), a.getStatus(), a.workedMinutes());
    }
}
