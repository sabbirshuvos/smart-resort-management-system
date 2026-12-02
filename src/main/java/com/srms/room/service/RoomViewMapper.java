package com.srms.room.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import com.srms.room.dto.AdminRoomRow;
import com.srms.room.dto.FacilityView;
import com.srms.room.dto.RoomCardView;
import com.srms.room.dto.RoomDetailView;
import com.srms.room.dto.RoomImageView;
import com.srms.room.entity.Facility;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomCategory;
import com.srms.room.entity.RoomImage;

/** Turns entities into plain view objects. Call it inside a transaction, because it reads lazy collections. */
public final class RoomViewMapper {

    public static final String IMAGE_FOLDER = "rooms";
    private static final int SHORT_DESCRIPTION_LENGTH = 110;

    private RoomViewMapper() {
    }

    public static String imageUrl(String fileName) {
        return "/uploads/" + IMAGE_FOLDER + "/" + fileName;
    }

    /** 0 to 3: picks the colour of the placeholder shown when a room has no photo. */
    public static int tone(RoomCategory category) {
        return Math.floorMod(category.getSortOrder() - 1, 4);
    }

    public static RoomCardView toCard(Room room, Integer nights) {
        BigDecimal estimate = nights == null ? null : room.getPricePerNight().multiply(BigDecimal.valueOf(nights));
        return new RoomCardView(
                room.getId(),
                room.getRoomNumber(),
                room.getCategory().getId(),
                room.getCategory().getName(),
                tone(room.getCategory()),
                shorten(room.getDescription()),
                room.getPricePerNight(),
                room.getMaxGuests(),
                primaryImageUrl(room),
                facilityNames(room),
                nights,
                estimate);
    }

    public static RoomDetailView toDetail(Room room) {
        List<RoomImageView> images = room.getImages().stream()
                .sorted(Comparator.comparing((RoomImage i) -> !i.isPrimaryImage())
                        .thenComparingInt(RoomImage::getSortOrder))
                .map(i -> new RoomImageView(i.getId(), imageUrl(i.getFileName()), i.isPrimaryImage()))
                .toList();
        List<FacilityView> facilities = room.getFacilities().stream()
                .sorted(Comparator.comparing(Facility::getName))
                .map(f -> new FacilityView(f.getId(), f.getName(), f.getIcon()))
                .toList();
        return new RoomDetailView(
                room.getId(),
                room.getRoomNumber(),
                room.getCategory().getId(),
                room.getCategory().getName(),
                tone(room.getCategory()),
                room.getDescription(),
                room.getPricePerNight(),
                room.getMaxGuests(),
                room.getStatus(),
                images,
                facilities);
    }

    public static AdminRoomRow toAdminRow(Room room) {
        return new AdminRoomRow(
                room.getId(),
                room.getRoomNumber(),
                room.getCategory().getName(),
                tone(room.getCategory()),
                room.getPricePerNight(),
                room.getMaxGuests(),
                room.getStatus(),
                primaryImageUrl(room),
                room.getFacilities().size());
    }

    private static String primaryImageUrl(Room room) {
        return room.getPrimaryImage().map(i -> imageUrl(i.getFileName())).orElse(null);
    }

    private static List<String> facilityNames(Room room) {
        return room.getFacilities().stream().map(Facility::getName).sorted().toList();
    }

    private static String shorten(String text) {
        if (text == null || text.length() <= SHORT_DESCRIPTION_LENGTH) {
            return text;
        }
        return text.substring(0, SHORT_DESCRIPTION_LENGTH).trim() + "\u2026";
    }
}
