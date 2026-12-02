package com.srms.employee.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.employee.dto.DepartmentForm;
import com.srms.employee.dto.DepartmentView;
import com.srms.employee.entity.Department;
import com.srms.employee.entity.Employee;
import com.srms.employee.repository.DepartmentRepository;
import com.srms.employee.repository.EmployeeRepository;
import com.srms.notification.service.AuditService;

/** Departments and their single manager. */
@Service
public class DepartmentService {

    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final AuditService audit;

    public DepartmentService(DepartmentRepository departments, EmployeeRepository employees, AuditService audit) {
        this.departments = departments;
        this.employees = employees;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<DepartmentView> list() {
        return departments.findAllByOrderByNameAsc().stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentView> listActive() {
        return departments.findByActiveTrueOrderByNameAsc().stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public DepartmentView get(Long id) {
        return toView(load(id));
    }

    @Transactional
    public Long create(DepartmentForm form) {
        String name = form.getName().trim();
        if (departments.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("A department with this name already exists.");
        }
        Department department = departments.save(new Department(name, blankToNull(form.getDescription())));
        assignManager(department, form.getManagerEmployeeId());
        audit.log("DEPARTMENT_CREATED", "Department", department.getId(), name);
        return department.getId();
    }

    @Transactional
    public void update(Long id, DepartmentForm form) {
        Department department = load(id);
        String name = form.getName().trim();
        if (departments.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException("A department with this name already exists.");
        }
        department.setName(name);
        department.setDescription(blankToNull(form.getDescription()));
        department.setActive(form.isActive());
        assignManager(department, form.getManagerEmployeeId());
        audit.log("DEPARTMENT_UPDATED", "Department", id, name);
    }

    /** The manager must be an enabled MANAGER account and cannot manage two departments. */
    private void assignManager(Department department, Long managerEmployeeId) {
        if (managerEmployeeId == null) {
            department.setManager(null);
            return;
        }
        Employee manager = employees.findById(managerEmployeeId)
                .orElseThrow(() -> new BusinessRuleException("The chosen manager was not found."));
        if (!manager.isManager()) {
            throw new BusinessRuleException("Only an employee with the Manager role can manage a department.");
        }
        if (!manager.getUser().isEnabled()) {
            throw new BusinessRuleException("The chosen manager's account is disabled.");
        }
        departments.findByManager_Id(managerEmployeeId).ifPresent(other -> {
            if (!other.getId().equals(department.getId())) {
                throw new BusinessRuleException("This manager already manages " + other.getName() + ".");
            }
        });
        department.setManager(manager);
        manager.setDepartment(department);   // a manager always belongs to the department they manage
    }

    private Department load(Long id) {
        return departments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department not found."));
    }

    private DepartmentView toView(Department d) {
        Employee manager = d.getManager();
        return new DepartmentView(d.getId(), d.getName(), d.getDescription(),
                manager == null ? null : manager.getId(), manager == null ? null : manager.getFullName(),
                employees.countByDepartment_Id(d.getId()), d.isActive());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
