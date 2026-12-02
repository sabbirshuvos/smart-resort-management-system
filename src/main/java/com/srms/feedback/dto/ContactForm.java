package com.srms.feedback.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ContactForm {

    @NotBlank(message = "Enter your name.")
    @Size(max = 100, message = "The name can be up to 100 characters.")
    private String name;

    @NotBlank(message = "Enter your email address.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 190, message = "The email can be up to 190 characters.")
    private String email;

    @NotBlank(message = "Enter a subject.")
    @Size(max = 120, message = "The subject can be up to 120 characters.")
    private String subject;

    @NotBlank(message = "Write your message.")
    @Size(max = 2000, message = "The message can be up to 2000 characters.")
    private String message;

    /** Honeypot: real visitors leave it empty. */
    private String website;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }
}
