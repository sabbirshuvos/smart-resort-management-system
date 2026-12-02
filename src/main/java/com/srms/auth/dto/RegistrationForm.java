package com.srms.auth.dto;

import com.srms.auth.validation.StrongPassword;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Guest registration form. There is deliberately no role field: new accounts are always guests. */
public class RegistrationForm {

    @NotBlank(message = "Enter your full name.")
    @Size(max = 120, message = "Use 120 characters or fewer.")
    private String fullName;

    @NotBlank(message = "Enter your email address.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 190, message = "Use 190 characters or fewer.")
    private String email;

    @NotBlank(message = "Enter your phone number.")
    @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Enter a valid phone number.")
    private String phone;

    @NotBlank(message = "Choose a password.")
    @StrongPassword
    private String password;

    @NotBlank(message = "Repeat your password.")
    private String confirmPassword;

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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
