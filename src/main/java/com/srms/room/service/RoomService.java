package com.srms.room.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.storage.FileStorageService;
import com.srms.room.dto.AdminRoomFilter;
import com.srms.room.dto.AdminRoomRow;
import com.srms.room.dto.RoomDetailView;
import com.srms.room.dto.RoomForm;
import com.srms.room.dto.RoomStats;
import com.srms.room.entity.Facility;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomCategory;
import com.srms.room.entity.RoomImage;
import com.srms.room.entity.RoomStatus;
import com.srms.room.repository.FacilityRepository;
import com.srms.room.repository.RoomCategoryRepository;
import com.srms.room.repository.RoomRepository;
import com.srms.room.specification.RoomSpecifications;

/** Admin-side room management: list, view, add, edit, deactivate and image handling. */
@Service
public class RoomService {

    public static final int MAX_IMAGES_PER_ROOM = 6;
    public static final int ADMIN_PAGE_SIZE = 10;

    private final RoomRepository roomRepository;
    private final RoomCategoryRepository categoryRepository;
    private final FacilityRepository facilityRepository;
    private final FileStorageService fileStorage;

    public RoomService(RoomRepository roomRepository, RoomCategoryRepository categoryRepository,
                       FacilityRepository facilityRepository, FileStorageService fileStorage) {
        this.roomRepository = roomRepository;
        this.categoryRepository = categoryRepository;
        this.facilityRepository = facilityRepository;
        this.fileStorage = fileStorage;
    }

    // ------------------------------------------------------------------ reading

    @Transactional(readOnly = true)
    public Page<AdminRoomRow> search(AdminRoomFilter filter, int page) {
        Specification<Room> spec = RoomSpecifications.hasStatus(filter.getStatus())
                .and(RoomSpecifications.inCategory(filter.getCategoryId()))
                .and(RoomSpecifications.matchesKeyword(filter.getQ()));
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), ADMIN_PAGE_SIZE, adminSort(filter.getSort()));
        return roomRepository.findAll(spec, pageRequest).map(RoomViewMapper::toAdminRow);
    }

    @Transactional(readOnly = true)
    public RoomDetailView getDetail(Long id) {
        return RoomViewMapper.toDetail(findRoom(id));
    }

    @Transactional(readOnly = true)
    public RoomForm getForm(Long id) {
        Room room = findRoom(id);
        RoomForm form = new RoomForm();
        form.setRoomNumber(room.getRoomNumber());
        form.setCategoryId(room.getCategory().getId());
        form.setDescription(room.getDescription());
        form.setPricePerNight(room.getPricePerNight());
        form.setMaxGuests(room.getMaxGuests());
        form.setStatus(room.getStatus());
        form.setFacilityIds(room.getFacilities().stream().map(Facility::getId).collect(Collectors.toList()));
        return form;
    }

    @Transactional(readOnly = true)
    public List<RoomCategory> categories() {
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Facility> facilities() {
        return facilityRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public RoomStats stats() {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : roomRepository.countByStatus()) {
            counts.put((String) row[0], (Long) row[1]);
        }
        long active = counts.getOrDefault(RoomStatus.ACTIVE.name(), 0L);
        long maintenance = counts.getOrDefault(RoomStatus.MAINTENANCE.name(), 0L);
        long inactive = counts.getOrDefault(RoomStatus.INACTIVE.name(), 0L);
        return new RoomStats(active + maintenance + inactive, active, maintenance, inactive);
    }

    // ------------------------------------------------------------------ writing

    @Transactional
    public Long create(RoomForm form, List<MultipartFile> files) {
        String roomNumber = normalizeRoomNumber(form.getRoomNumber());
        if (roomRepository.existsByRoomNumberIgnoreCase(roomNumber)) {
            throw new DuplicateRoomNumberException(roomNumber);
        }
        Room room = new Room(roomNumber, findCategory(form.getCategoryId()),
                form.getPricePerNight(), form.getMaxGuests());
        applyForm(room, form);

        List<MultipartFile> uploads = nonEmpty(files);
        checkImageLimit(0, uploads.size());
        List<String> stored = storeAll(uploads);
        stored.forEach(room::addImage);
        try {
            return roomRepository.save(room).getId();
        } catch (RuntimeException ex) {
            stored.forEach(name -> fileStorage.deleteQuietly(RoomViewMapper.IMAGE_FOLDER, name));
            throw ex;
        }
    }

    @Transactional
    public void update(Long id, RoomForm form, List<MultipartFile> files) {
        Room room = findRoom(id);
        String roomNumber = normalizeRoomNumber(form.getRoomNumber());
        if (roomRepository.existsByRoomNumberIgnoreCaseAndIdNot(roomNumber, id)) {
            throw new DuplicateRoomNumberException(roomNumber);
        }
        List<MultipartFile> uploads = nonEmpty(files);
        checkImageLimit(room.getImages().size(), uploads.size());

        room.setRoomNumber(roomNumber);
        room.setCategory(findCategory(form.getCategoryId()));
        room.setPricePerNight(form.getPricePerNight());
        room.setMaxGuests(form.getMaxGuests());
        applyForm(room, form);

        List<String> stored = storeAll(uploads);
        stored.forEach(room::addImage);
    }

    @Transactional
    public void changeStatus(Long id, RoomStatus status) {
        findRoom(id).setStatus(status);
    }

    @Transactional
    public void removeImage(Long roomId, Long imageId) {
        Room room = findRoom(roomId);
        RoomImage image = findImage(room, imageId);
        boolean wasPrimary = image.isPrimaryImage();
        room.getImages().remove(image);
        if (wasPrimary && !room.getImages().isEmpty()) {
            room.getImages().get(0).setPrimaryImage(true);
        }
        fileStorage.deleteQuietly(RoomViewMapper.IMAGE_FOLDER, image.getFileName());
    }

    @Transactional
    public void makePrimary(Long roomId, Long imageId) {
        Room room = findRoom(roomId);
        RoomImage chosen = findImage(room, imageId);
        room.getImages().forEach(i -> i.setPrimaryImage(i.equals(chosen)));
    }

    // ------------------------------------------------------------------ helpers

    private void applyForm(Room room, RoomForm form) {
        String description = form.getDescription() == null ? null : form.getDescription().trim();
        room.setDescription(description == null || description.isEmpty() ? null : description);
        room.setStatus(form.getStatus());

        Set<Long> ids = Set.copyOf(form.getFacilityIds());
        List<Facility> chosen = facilityRepository.findAllById(ids);
        if (chosen.size() != ids.size()) {
            throw new BusinessRuleException("One of the selected facilities no longer exists.");
        }
        room.getFacilities().clear();
        room.getFacilities().addAll(chosen);
    }

    private List<String> storeAll(List<MultipartFile> uploads) {
        List<String> stored = new ArrayList<>();
        try {
            for (MultipartFile file : uploads) {
                stored.add(fileStorage.storeImage(file, RoomViewMapper.IMAGE_FOLDER));
            }
        } catch (RuntimeException ex) {
            stored.forEach(name -> fileStorage.deleteQuietly(RoomViewMapper.IMAGE_FOLDER, name));
            throw ex;
        }
        return stored;
    }

    private void checkImageLimit(int existing, int uploading) {
        if (existing + uploading > MAX_IMAGES_PER_ROOM) {
            throw new BusinessRuleException("A room can have at most " + MAX_IMAGES_PER_ROOM + " images.");
        }
    }

    private static List<MultipartFile> nonEmpty(List<MultipartFile> files) {
        if (files == null) {
            return List.of();
        }
        return files.stream().filter(f -> f != null && !f.isEmpty()).toList();
    }

    private static String normalizeRoomNumber(String roomNumber) {
        return roomNumber.trim().toUpperCase(Locale.ROOT);
    }

    private Room findRoom(Long id) {
        return roomRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found."));
    }

    private RoomCategory findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessRuleException("The selected category no longer exists."));
    }

    private static RoomImage findImage(Room room, Long imageId) {
        return room.getImages().stream().filter(i -> i.getId().equals(imageId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Image not found."));
    }

    private static Sort adminSort(String key) {
        String value = key == null ? "" : key;
        return switch (value) {
            case "price_asc" -> Sort.by("pricePerNight").and(Sort.by("roomNumber"));
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "pricePerNight").and(Sort.by("roomNumber"));
            case "newest" -> Sort.by(Sort.Direction.DESC, "id");
            default -> Sort.by("roomNumber");
        };
    }
}
