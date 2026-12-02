package com.srms.employee.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.srms.employee.entity.Employee;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> inDepartment(Long departmentId) {
        return departmentId == null ? (r, q, cb) -> cb.conjunction()
                : (r, q, cb) -> cb.equal(r.get("department").get("id"), departmentId);
    }

    public static Specification<Employee> enabled(Boolean enabled) {
        return enabled == null ? (r, q, cb) -> cb.conjunction()
                : (r, q, cb) -> cb.equal(r.get("user").get("enabled"), enabled);
    }

    /** Matches the name, email, employee code or job title. */
    public static Specification<Employee> matches(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return (r, q, cb) -> cb.conjunction();
        }
        String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (r, q, cb) -> cb.or(
                cb.like(cb.lower(r.get("user").get("fullName")), pattern, '\\'),
                cb.like(cb.lower(r.get("user").get("email")), pattern, '\\'),
                cb.like(cb.lower(r.get("employeeCode")), pattern, '\\'),
                cb.like(cb.lower(r.get("jobTitle")), pattern, '\\'));
    }
}
