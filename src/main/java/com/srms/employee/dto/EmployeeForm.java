package com.srms.employee.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.srms.user.entity.RoleName;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Create or edit a staff member. The email, role and password are only used when creating. */
public class EmployeeForm {

    @NotBlank(message = "Enter the full name.")
    @Size(max = 120, message = "Keep the name under 120 characters.")
    private String fullName;

    @Email(message = "Enter a valid email address.")
    @Size(max = 190, message = "Keep the email under 190 characters.")
    private String email;

    /** Temporary password (create only). The staff member must change it at first login. */
    private String password;

    private RoleName role = RoleName.EMPLOYEE;

    private Long departmentId;

    @NotBlank(message = "Enter the job title.")
    @Size(max = 80, message = "Keep the job title under 80 characters.")
    private String jobTitle;

    @Size(max = 30, message = "Keep the phone number under 30 characters.")
    private String phone;

    @Size(max = 120, message = "Keep the emergency contact under 120 characters.")
    private String emergencyContact;

    @NotNull(message = "Enter the hire date.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hireDate = LocalDate.now();

    public static EmployeeForm from(EmployeeView view) {
        EmployeeForm form = new EmployeeForm();
        form.fullName = view.fullName();
        form.email = view.email();
        form.role = view.role();
        form.departmentId = view.departmentId();
        form.jobTitle = view.jobTitle();
        form.phone = view.phone();
        form.emergencyContact = view.emergencyContact();
        form.hireDate = view.hireDate();
        return form;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public RoleName getRole() {
        return role;
    }

    public void setRole(RoleName role) {
        this.role = role;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }
}
