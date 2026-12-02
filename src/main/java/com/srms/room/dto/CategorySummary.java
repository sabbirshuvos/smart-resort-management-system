package com.srms.room.dto;

import java.math.BigDecimal;

/** A room category with the number of bookable rooms and the lowest nightly price. fromPrice may be null. */
public record CategorySummary(
        Long id,
        String name,
        String description,
        int tone,
        int roomCount,
        BigDecimal fromPrice) {
}
