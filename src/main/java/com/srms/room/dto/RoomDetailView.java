package com.srms.room.dto;

import java.math.BigDecimal;
import java.util.List;

import com.srms.room.entity.RoomStatus;

public record RoomDetailView(
        Long id,
        String roomNumber,
        Long categoryId,
        String categoryName,
        int categoryTone,
        String description,
        BigDecimal pricePerNight,
        int maxGuests,
        RoomStatus status,
        List<RoomImageView> images,
        List<FacilityView> facilities) {
}
