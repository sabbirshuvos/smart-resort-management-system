package com.srms.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReviewForm {

    @NotNull(message = "Choose your stay.")
    private Long bookingId;

    @NotNull(message = "Choose a rating.")
    @Min(value = 1, message = "The rating must be between 1 and 5.")
    @Max(value = 5, message = "The rating must be between 1 and 5.")
    private Integer rating;

    @NotBlank(message = "Add a short title.")
    @Size(max = 100, message = "The title can be up to 100 characters.")
    private String title;

    @NotBlank(message = "Tell us about your stay.")
    @Size(max = 1500, message = "The review can be up to 1500 characters.")
    private String comment;

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
