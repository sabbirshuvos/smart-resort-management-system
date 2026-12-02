package com.srms.employee.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.srms.user.entity.RoleName;

public record EmployeeView(
        Long id,
        String code,
        Long userId,
        String fullName,
        String email,
        RoleName role,
        boolean enabled,
        Long departmentId,
        String departmentName,
        String jobTitle,
        String phone,
        String emergencyContact,
        LocalDate hireDate,
        LocalDateTime lastLoginAt) {
}
