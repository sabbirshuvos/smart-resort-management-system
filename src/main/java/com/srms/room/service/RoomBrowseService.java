package com.srms.room.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.booking.service.AvailabilityService;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.room.dto.CategorySummary;
import com.srms.room.dto.FacilityView;
import com.srms.room.dto.HomePageData;
import com.srms.room.dto.RoomCardView;
import com.srms.room.dto.RoomDetailView;
import com.srms.room.dto.RoomSearchCriteria;
import com.srms.room.entity.Facility;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomCategory;
import com.srms.room.entity.RoomStatus;
import com.srms.room.repository.RoomCategoryRepository;
import com.srms.room.repository.RoomRepository;
import com.srms.room.specification.RoomSpecifications;

/** Public-side room queries. Only ACTIVE rooms are ever returned. */
@Service
@Transactional(readOnly = true)
public class RoomBrowseService {

    public static final int PAGE_SIZE = 9;
    private static final int FEATURED_ROOMS = 6;
    private static final int GALLERY_IMAGES = 8;

    private final RoomRepository roomRepository;
    private final RoomCategoryRepository categoryRepository;
    private final AvailabilityService availabilityService;

    public RoomBrowseService(RoomRepository roomRepository, RoomCategoryRepository categoryRepository,
                             AvailabilityService availabilityService) {
        this.roomRepository = roomRepository;
        this.categoryRepository = categoryRepository;
        this.availabilityService = availabilityService;
    }

    public HomePageData homePage() {
        List<Room> activeRooms = roomRepository.findAll(
                RoomSpecifications.hasStatus(RoomStatus.ACTIVE), Sort.by(Sort.Direction.DESC, "id"));

        List<CategorySummary> categories = categoryRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(category -> summarize(category, activeRooms))
                .toList();

        List<RoomCardView> featured = activeRooms.stream()
                .limit(FEATURED_ROOMS)
                .map(room -> RoomViewMapper.toCard(room, null))
                .toList();

        Map<Long, Facility> facilitiesInUse = new LinkedHashMap<>();
        activeRooms.forEach(room -> room.getFacilities().forEach(f -> facilitiesInUse.putIfAbsent(f.getId(), f)));
        List<FacilityView> facilities = facilitiesInUse.values().stream()
                .sorted(Comparator.comparing(Facility::getName))
                .map(f -> new FacilityView(f.getId(), f.getName(), f.getIcon()))
                .toList();

        List<String> gallery = activeRooms.stream()
                .flatMap(room -> room.getImages().stream())
                .map(image -> RoomViewMapper.imageUrl(image.getFileName()))
                .limit(GALLERY_IMAGES)
                .toList();

        return new HomePageData(categories, featured, facilities, gallery);
    }

    public Page<RoomCardView> search(RoomSearchCriteria criteria, int page) {
        Specification<Room> spec = RoomSpecifications.hasStatus(RoomStatus.ACTIVE)
                .and(RoomSpecifications.inCategory(criteria.getCategoryId()))
                .and(RoomSpecifications.fitsGuests(criteria.getGuests()))
                .and(RoomSpecifications.priceAtLeast(criteria.getMinPrice()))
                .and(RoomSpecifications.priceAtMost(criteria.getMaxPrice()))
                .and(RoomSpecifications.hasAllFacilities(criteria.getFacilityIds()));

        Integer nights = criteria.nights();
        if (nights != null) {
            // Rooms with a confirmed or checked-in booking that overlaps the dates are not offered.
            spec = spec.and(RoomSpecifications.idNotIn(
                    availabilityService.bookedRoomIds(criteria.getCheckIn(), criteria.getCheckOut())));
        }
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), PAGE_SIZE, sortFor(criteria.getSort()));
        return roomRepository.findAll(spec, pageRequest).map(room -> RoomViewMapper.toCard(room, nights));
    }

    /** @throws ResourceNotFoundException if the room does not exist or is not ACTIVE */
    public RoomDetailView getActiveRoom(Long id) {
        Room room = roomRepository.findById(id)
                .filter(r -> r.getStatus() == RoomStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found."));
        return RoomViewMapper.toDetail(room);
    }

    public List<RoomCardView> similarRooms(Long roomId, Long categoryId, int limit) {
        Specification<Room> spec = RoomSpecifications.hasStatus(RoomStatus.ACTIVE)
                .and(RoomSpecifications.inCategory(categoryId));
        return roomRepository.findAll(spec, Sort.by("pricePerNight")).stream()
                .filter(room -> !room.getId().equals(roomId))
                .limit(limit)
                .map(room -> RoomViewMapper.toCard(room, null))
                .toList();
    }

    public List<RoomCategory> categories() {
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    /** Facilities offered by at least one bookable room, for the search filter. */
    public List<FacilityView> facilitiesInUse() {
        return homePage().facilities();
    }

    private static CategorySummary summarize(RoomCategory category, List<Room> activeRooms) {
        List<Room> inCategory = activeRooms.stream()
                .filter(r -> r.getCategory().getId().equals(category.getId()))
                .toList();
        BigDecimal lowest = inCategory.stream().map(Room::getPricePerNight).min(Comparator.naturalOrder()).orElse(null);
        return new CategorySummary(category.getId(), category.getName(), category.getDescription(),
                RoomViewMapper.tone(category), inCategory.size(), lowest);
    }

    private static Sort sortFor(String key) {
        String value = key == null ? "" : key;
        return switch (value) {
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "pricePerNight").and(Sort.by("roomNumber"));
            case "capacity" -> Sort.by(Sort.Direction.DESC, "maxGuests").and(Sort.by("pricePerNight"));
            default -> Sort.by("pricePerNight").and(Sort.by("roomNumber"));
        };
    }
}
