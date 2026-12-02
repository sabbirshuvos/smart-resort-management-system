package com.srms.room.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.srms.room.entity.RoomStatus;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Add / edit room form. Images are uploaded separately as multipart files. */
public class RoomForm {

    @NotBlank(message = "Enter a room number.")
    @Size(max = 20, message = "Use 20 characters or fewer.")
    @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9\\-]*$", message = "Use letters, numbers and hyphens only.")
    private String roomNumber;

    @NotNull(message = "Choose a category.")
    private Long categoryId;

    @Size(max = 2000, message = "Use 2000 characters or fewer.")
    private String description;

    @NotNull(message = "Enter the price per night.")
    @DecimalMin(value = "1.00", message = "The price must be at least 1.00.")
    @DecimalMax(value = "99999999.99", message = "That price is too high.")
    @Digits(integer = 8, fraction = 2, message = "Use at most 2 decimal places.")
    private BigDecimal pricePerNight;

    @NotNull(message = "Enter the maximum number of guests.")
    @Min(value = 1, message = "At least 1 guest.")
    @Max(value = 12, message = "At most 12 guests.")
    private Integer maxGuests = 2;

    @NotNull(message = "Choose a status.")
    private RoomStatus status = RoomStatus.ACTIVE;

    private List<Long> facilityIds = new ArrayList<>();

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(BigDecimal pricePerNight) {
        this.pricePerNight = pricePerNight;
    }

    public Integer getMaxGuests() {
        return maxGuests;
    }

    public void setMaxGuests(Integer maxGuests) {
        this.maxGuests = maxGuests;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public List<Long> getFacilityIds() {
        return facilityIds;
    }

    public void setFacilityIds(List<Long> facilityIds) {
        this.facilityIds = facilityIds == null ? new ArrayList<>() : facilityIds;
    }
}
