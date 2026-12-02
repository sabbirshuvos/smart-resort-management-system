package com.srms.employee.entity;

import java.time.LocalDate;

import com.srms.common.entity.BaseEntity;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** Staff profile (employees and managers). Name, email and role live on the linked user account. */
@Entity
@Table(name = "employees")
public class Employee extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    private String employeeCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(name = "job_title", nullable = false, length = 80)
    private String jobTitle;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "emergency_contact", length = 120)
    private String emergencyContact;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    protected Employee() {
        // required by JPA
    }

    public Employee(User user, String employeeCode, Department department, String jobTitle, LocalDate hireDate) {
        this.user = user;
        this.employeeCode = employeeCode;
        this.department = department;
        this.jobTitle = jobTitle;
        this.hireDate = hireDate;
    }

    public boolean isManager() {
        return user.getRole().getRoleName() == RoleName.MANAGER;
    }

    public Long getDepartmentId() {
        return department == null ? null : department.getId();
    }

    public String getFullName() {
        return user.getFullName();
    }

    public User getUser() {
        return user;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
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
