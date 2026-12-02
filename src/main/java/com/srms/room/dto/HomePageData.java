package com.srms.room.dto;

import java.util.List;

public record HomePageData(
        List<CategorySummary> categories,
        List<RoomCardView> featuredRooms,
        List<FacilityView> facilities,
        List<String> galleryImages) {
}
