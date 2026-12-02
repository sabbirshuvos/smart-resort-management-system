package com.srms.room.dto;

import java.math.BigDecimal;

import com.srms.room.entity.RoomStatus;

public record AdminRoomRow(
        Long id,
        String roomNumber,
        String categoryName,
        int categoryTone,
        BigDecimal pricePerNight,
        int maxGuests,
        RoomStatus status,
        String imageUrl,
        int facilityCount) {
}
