package com.srms.room.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

/** Public room search filters, bound from the query string. */
public class RoomSearchCriteria {

    public static final int MAX_NIGHTS = 30;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkIn;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkOut;

    private Integer guests;
    private Long categoryId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private List<Long> facilityIds = new ArrayList<>();
    private String sort;

    /** @return an error message, or null when the dates are empty or valid */
    public String validateDates(LocalDate today) {
        if (checkIn == null && checkOut == null) {
            return null;
        }
        if (checkIn == null || checkOut == null) {
            return "Choose both a check-in and a check-out date.";
        }
        if (checkIn.isBefore(today)) {
            return "Check-in can't be in the past.";
        }
        if (!checkOut.isAfter(checkIn)) {
            return "Check-out must be after check-in.";
        }
        if (ChronoUnit.DAYS.between(checkIn, checkOut) > MAX_NIGHTS) {
            return "Stays are limited to " + MAX_NIGHTS + " nights.";
        }
        return null;
    }

    public void clearDates() {
        this.checkIn = null;
        this.checkOut = null;
    }

    /** Number of nights, or null when no valid dates are set. Call validateDates first. */
    public Integer nights() {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            return null;
        }
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public void setCheckIn(LocalDate checkIn) {
        this.checkIn = checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public void setCheckOut(LocalDate checkOut) {
        this.checkOut = checkOut;
    }

    public Integer getGuests() {
        return guests;
    }

    public void setGuests(Integer guests) {
        this.guests = guests;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public List<Long> getFacilityIds() {
        return facilityIds;
    }

    public void setFacilityIds(List<Long> facilityIds) {
        this.facilityIds = facilityIds == null ? new ArrayList<>() : facilityIds;
    }

    public String getSort() {
        return sort;
    }

    public void setSort(String sort) {
        this.sort = sort;
    }
}
