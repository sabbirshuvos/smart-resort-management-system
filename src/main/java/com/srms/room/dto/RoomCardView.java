package com.srms.room.dto;

import java.math.BigDecimal;
import java.util.List;

/** A room as shown on a card (home page, search results). estimatedTotal is room charge only, or null. */
public record RoomCardView(
        Long id,
        String roomNumber,
        Long categoryId,
        String categoryName,
        int categoryTone,
        String shortDescription,
        BigDecimal pricePerNight,
        int maxGuests,
        String imageUrl,
        List<String> facilityNames,
        Integer nights,
        BigDecimal estimatedTotal) {
}
