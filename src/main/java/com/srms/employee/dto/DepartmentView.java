package com.srms.employee.dto;

public record DepartmentView(Long id, String name, String description, Long managerId, String managerName,
                             long employeeCount, boolean active) {
}
