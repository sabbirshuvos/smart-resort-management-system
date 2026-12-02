package com.srms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DepartmentForm {

    @NotBlank(message = "Enter the department name.")
    @Size(max = 80, message = "Keep the name under 80 characters.")
    private String name;

    @Size(max = 255, message = "Keep the description under 255 characters.")
    private String description;

    private Long managerEmployeeId;

    private boolean active = true;

    public static DepartmentForm from(DepartmentView view) {
        DepartmentForm form = new DepartmentForm();
        form.name = view.name();
        form.description = view.description();
        form.managerEmployeeId = view.managerId();
        form.active = view.active();
        return form;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getManagerEmployeeId() {
        return managerEmployeeId;
    }

    public void setManagerEmployeeId(Long managerEmployeeId) {
        this.managerEmployeeId = managerEmployeeId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
