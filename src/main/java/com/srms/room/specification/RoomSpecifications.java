package com.srms.room.specification;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.srms.room.entity.Room;
import com.srms.room.entity.RoomStatus;

import jakarta.persistence.criteria.Join;

/** Building blocks for room searches. Every filter is optional: a null value adds no restriction. */
public final class RoomSpecifications {

    private RoomSpecifications() {
    }

    public static Specification<Room> all() {
        return (root, query, cb) -> cb.conjunction();
    }

    public static Specification<Room> hasStatus(RoomStatus status) {
        return status == null ? all() : (root, query, cb) -> cb.equal(root.get("status"), status.name());
    }

    public static Specification<Room> inCategory(Long categoryId) {
        return categoryId == null ? all() : (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Room> fitsGuests(Integer guests) {
        return guests == null ? all() : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("maxGuests"), guests);
    }

    public static Specification<Room> priceAtLeast(BigDecimal min) {
        return min == null ? all() : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("pricePerNight"), min);
    }

    public static Specification<Room> priceAtMost(BigDecimal max) {
        return max == null ? all() : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("pricePerNight"), max);
    }

    /** Excludes rooms that are already booked for the requested dates. */
    public static Specification<Room> idNotIn(Collection<Long> ids) {
        return ids == null || ids.isEmpty() ? all() : (root, query, cb) -> cb.not(root.get("id").in(ids));
    }

    /** Matches the room number or the category name, ignoring case. */
    public static Specification<Room> matchesKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return all();
        }
        String pattern = "%" + escapeLike(keyword.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("roomNumber")), pattern, '\\'),
                cb.like(cb.lower(root.get("category").get("name")), pattern, '\\'));
    }

    /** The room must offer every selected facility. */
    public static Specification<Room> hasAllFacilities(Collection<Long> facilityIds) {
        if (facilityIds == null || facilityIds.isEmpty()) {
            return all();
        }
        return (root, query, cb) -> {
            var predicates = facilityIds.stream().distinct().map(id -> {
                Join<Object, Object> join = root.join("facilities");
                return cb.equal(join.get("id"), id);
            }).toArray(jakarta.persistence.criteria.Predicate[]::new);
            return cb.and(predicates);
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
