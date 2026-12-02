package com.srms.employee.service;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.auth.validation.PasswordRules;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.sequence.CodeGenerator;
import com.srms.employee.dto.EmployeeForm;
import com.srms.employee.dto.EmployeeView;
import com.srms.employee.entity.Department;
import com.srms.employee.entity.Employee;
import com.srms.employee.repository.DepartmentRepository;
import com.srms.employee.repository.EmployeeRepository;
import com.srms.employee.repository.EmployeeSpecifications;
import com.srms.notification.service.AuditService;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;
import com.srms.user.service.UserService;

/**
 * Staff accounts and profiles, plus the department-scoped access checks used by every other staff module:
 * an Admin may reach any employee, a Manager only employees of their own department, an Employee only themselves.
 */
@Service
public class EmployeeService {

    public static final int PAGE_SIZE = 15;
    /** Matches no department, so a manager without a department sees nothing. */
    public static final Long NO_DEPARTMENT = -1L;
    private static final Set<RoleName> STAFF_ROLES = Set.of(RoleName.EMPLOYEE, RoleName.MANAGER);

    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final UserService userService;
    private final CodeGenerator codes;
    private final AuditService audit;

    public EmployeeService(EmployeeRepository employees, DepartmentRepository departments, UserService userService,
                           CodeGenerator codes, AuditService audit) {
        this.employees = employees;
        this.departments = departments;
        this.userService = userService;
        this.codes = codes;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ admin operations

    @Transactional
    public Long create(EmployeeForm form) {
        if (form.getRole() == null || !STAFF_ROLES.contains(form.getRole())) {
            throw new BusinessRuleException("Staff accounts must be either Employee or Manager.");
        }
        if (form.getEmail() == null || form.getEmail().isBlank()) {
            throw new BusinessRuleException("Enter the staff member's email address.");
        }
        if (form.getPassword() == null || !PasswordRules.isStrong(form.getPassword())) {
            throw new BusinessRuleException("Temporary password: " + PasswordRules.MESSAGE);
        }
        Department department = department(form.getDepartmentId());
        User user = userService.createUser(form.getFullName(), form.getEmail(), form.getPassword(), form.getRole(), true);
        Employee employee = employees.save(new Employee(user, codes.employeeCode(), department,
                form.getJobTitle().trim(), form.getHireDate()));
        employee.setPhone(blankToNull(form.getPhone()));
        employee.setEmergencyContact(blankToNull(form.getEmergencyContact()));
        if (department != null && form.getRole() == RoleName.MANAGER && department.getManager() == null) {
            department.setManager(employee);
        }
        audit.log("EMPLOYEE_CREATED", "Employee", employee.getId(), employee.getEmployeeCode() + " " + form.getRole());
        return employee.getId();
    }

    @Transactional
    public void update(Long id, EmployeeForm form) {
        Employee employee = load(id);
        Department department = department(form.getDepartmentId());
        Department previous = employee.getDepartment();
        if (employee.isManager() && previous != null && previous.getManager() != null
                && previous.getManager().getId().equals(employee.getId())
                && (department == null || !department.getId().equals(previous.getId()))) {
            throw new BusinessRuleException("This person manages " + previous.getName()
                    + ". Assign another manager to that department before moving them.");
        }
        employee.getUser().setFullName(form.getFullName().trim());
        employee.setDepartment(department);
        employee.setJobTitle(form.getJobTitle().trim());
        employee.setPhone(blankToNull(form.getPhone()));
        employee.setEmergencyContact(blankToNull(form.getEmergencyContact()));
        employee.setHireDate(form.getHireDate());
        audit.log("EMPLOYEE_UPDATED", "Employee", id, employee.getEmployeeCode());
    }

    @Transactional
    public void setEnabled(Long id, boolean enabled) {
        Employee employee = load(id);
        if (!enabled) {
            departments.findByManager_Id(id).ifPresent(d -> d.setManager(null));
        }
        employee.getUser().setEnabled(enabled);
        audit.log(enabled ? "EMPLOYEE_ENABLED" : "EMPLOYEE_DISABLED", "Employee", id, employee.getEmployeeCode());
    }

    @Transactional
    public void resetPassword(Long id, String temporaryPassword) {
        Employee employee = load(id);
        userService.resetPassword(employee.getUser().getId(), temporaryPassword);
        audit.log("EMPLOYEE_PASSWORD_RESET", "Employee", id, employee.getEmployeeCode());
    }

    @Transactional(readOnly = true)
    public Page<EmployeeView> search(String keyword, Long departmentId, Boolean enabled, Long scopeDepartmentId, int page) {
        Specification<Employee> spec = EmployeeSpecifications.matches(keyword)
                .and(EmployeeSpecifications.inDepartment(scopeDepartmentId != null ? scopeDepartmentId : departmentId))
                .and(EmployeeSpecifications.enabled(enabled));
        return employees.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("user.fullName")))
                .map(EmployeeService::toView);
    }

    @Transactional(readOnly = true)
    public EmployeeView get(Long id) {
        return toView(load(id));
    }

    @Transactional(readOnly = true)
    public List<EmployeeView> activeStaff() {
        return employees.findAllActive().stream().map(EmployeeService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeView> activeManagers() {
        return employees.findAllActive().stream().filter(Employee::isManager).map(EmployeeService::toView).toList();
    }

    // ------------------------------------------------------------------ access checks used by other modules

    @Transactional(readOnly = true)
    public Employee requireByUserId(Long userId) {
        return employees.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No staff profile exists for this account."));
    }

    @Transactional(readOnly = true)
    public Employee requireById(Long employeeId) {
        return load(employeeId);
    }

    /** The department a manager is responsible for, or null. */
    @Transactional(readOnly = true)
    public Long departmentIdOfUser(Long userId) {
        return employees.findByUser_Id(userId).map(Employee::getDepartmentId).orElse(null);
    }

    /**
     * Returns the employee if the manager may see them (same department). Everyone else is "not found",
     * so a manager can't even tell that a record in another department exists.
     */
    @Transactional(readOnly = true)
    public Employee requireManaged(Long managerUserId, Long employeeId) {
        Employee manager = requireByUserId(managerUserId);
        Employee target = load(employeeId);
        if (manager.getDepartmentId() == null || !manager.getDepartmentId().equals(target.getDepartmentId())) {
            throw new ResourceNotFoundException("Employee not found.");
        }
        return target;
    }

    /**
     * Staff-side access rule in one place: an Admin reaches every employee, a Manager only their own department,
     * anyone else nobody (answered as "not found").
     */
    @Transactional(readOnly = true)
    public Employee requireAccessible(Long actorUserId, RoleName actorRole, Long employeeId) {
        if (actorRole == RoleName.ADMIN) {
            return load(employeeId);
        }
        if (actorRole == RoleName.MANAGER) {
            return requireManaged(actorUserId, employeeId);
        }
        throw new ResourceNotFoundException("Employee not found.");
    }

    /** The department id a staff member's list is limited to: null for Admin (everything), the manager's department otherwise. */
    @Transactional(readOnly = true)
    public Long scopeDepartment(Long actorUserId, RoleName actorRole) {
        if (actorRole == RoleName.ADMIN) {
            return null;
        }
        Long departmentId = departmentIdOfUser(actorUserId);
        if (departmentId == null) {
            return NO_DEPARTMENT;
        }
        return departmentId;
    }

    @Transactional(readOnly = true)
    public List<EmployeeView> departmentStaff(Long departmentId) {
        if (departmentId == null) {
            return List.of();
        }
        return employees.findByDepartment_IdOrderByUser_FullNameAsc(departmentId).stream().map(EmployeeService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<Employee> activeInDepartment(Long departmentId) {
        return departmentId == null ? List.of() : employees.findActiveInDepartment(departmentId);
    }

    @Transactional(readOnly = true)
    public long activeCount() {
        return employees.countActive();
    }

    // ------------------------------------------------------------------ self service

    @Transactional(readOnly = true)
    public EmployeeView profileOf(Long userId) {
        return toView(requireByUserId(userId));
    }

    @Transactional
    public void updateOwnContact(Long userId, String phone, String emergencyContact) {
        Employee employee = requireByUserId(userId);
        employee.setPhone(blankToNull(phone));
        employee.setEmergencyContact(blankToNull(emergencyContact));
    }

    // ------------------------------------------------------------------ helpers

    private Employee load(Long id) {
        return employees.findById(id).orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
    }

    private Department department(Long id) {
        if (id == null) {
            return null;
        }
        return departments.findById(id).orElseThrow(() -> new BusinessRuleException("The chosen department was not found."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static EmployeeView toView(Employee e) {
        Department d = e.getDepartment();
        User u = e.getUser();
        return new EmployeeView(e.getId(), e.getEmployeeCode(), u.getId(), u.getFullName(), u.getEmail(),
                u.getRole().getRoleName(), u.isEnabled(), d == null ? null : d.getId(), d == null ? null : d.getName(),
                e.getJobTitle(), e.getPhone(), e.getEmergencyContact(), e.getHireDate(), u.getLastLoginAt());
    }
}
