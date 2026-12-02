package com.srms.feedback.dto;

import com.srms.feedback.entity.ComplaintCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ComplaintForm {

    private Long bookingId;

    @NotNull(message = "Choose a category.")
    private ComplaintCategory category;

    @NotBlank(message = "Enter a subject.")
    @Size(max = 120, message = "The subject can be up to 120 characters.")
    private String subject;

    @NotBlank(message = "Describe the problem.")
    @Size(max = 1500, message = "The description can be up to 1500 characters.")
    private String description;

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public ComplaintCategory getCategory() {
        return category;
    }

    public void setCategory(ComplaintCategory category) {
        this.category = category;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
