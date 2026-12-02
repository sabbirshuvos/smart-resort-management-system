package com.srms.resortservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ServiceRequestForm {

    @NotNull(message = "Choose your stay.")
    private Long bookingId;

    @NotNull(message = "Choose a service.")
    private Long serviceItemId;

    @NotNull(message = "Enter a quantity.")
    @Min(value = 1, message = "The quantity must be at least 1.")
    @Max(value = 20, message = "The quantity can be at most 20.")
    private Integer quantity = 1;

    @Size(max = 300, message = "Notes can be up to 300 characters.")
    private String notes;

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Long getServiceItemId() {
        return serviceItemId;
    }

    public void setServiceItemId(Long serviceItemId) {
        this.serviceItemId = serviceItemId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
