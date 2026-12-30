package com.srms.room.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.srms.room.entity.Facility;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomCategory;
import com.srms.room.entity.RoomStatus;
import com.srms.room.repository.FacilityRepository;
import com.srms.room.repository.RoomCategoryRepository;
import com.srms.room.repository.RoomRepository;

/**
 * Local development runner. The separate, opt-in showcase reuses only the catalogue.
 * Runs only in the "dev" profile AND only when SRMS_DEMO_DATA=true. It never runs in production,
 * and it does nothing if rooms already exist.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "srms.demo-data.enabled", havingValue = "true")
public class DemoRoomSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoRoomSeeder.class);

    private record Sample(String number, String category, String price, int guests, RoomStatus status,
                          String description, List<String> facilities) {
    }

    private static final List<String> BASIC = List.of("Free Wi-Fi", "Air conditioning", "Flat-screen TV");

    private final RoomRepository roomRepository;
    private final RoomCategoryRepository categoryRepository;
    private final FacilityRepository facilityRepository;

    public DemoRoomSeeder(RoomRepository roomRepository, RoomCategoryRepository categoryRepository,
                          FacilityRepository facilityRepository) {
        this.roomRepository = roomRepository;
        this.categoryRepository = categoryRepository;
        this.facilityRepository = facilityRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        populateEmptyCatalogue(roomRepository, categoryRepository, facilityRepository);
    }

    /** Shared inventory only. Call inside a transaction, with the appropriate profile guard. */
    static void populateEmptyCatalogue(RoomRepository roomRepository, RoomCategoryRepository categoryRepository,
                                       FacilityRepository facilityRepository) {
        if (roomRepository.count() > 0) {
            log.info("Demo data skipped: rooms already exist.");
            return;
        }
        Map<String, RoomCategory> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(RoomCategory::getName, Function.identity()));
        Map<String, Facility> facilities = facilityRepository.findAll().stream()
                .collect(Collectors.toMap(Facility::getName, Function.identity()));

        for (Sample sample : samples()) {
            RoomCategory category = categories.get(sample.category());
            if (category == null) {
                continue;
            }
            Room room = new Room(sample.number(), category, new BigDecimal(sample.price()), sample.guests());
            room.setDescription(sample.description());
            room.setStatus(sample.status());
            sample.facilities().stream().map(facilities::get).filter(f -> f != null)
                    .forEach(f -> room.getFacilities().add(f));
            roomRepository.save(room);
        }
        log.info("Demo data created: {} sample rooms.", roomRepository.count());
    }

    private static List<Sample> samples() {
        return List.of(
                new Sample("101", "Standard Room", "4500.00", 2, RoomStatus.ACTIVE,
                        "A bright, quiet room with a comfortable double bed, a work desk and a private bathroom. "
                                + "Ideal for a short stay or a business trip.",
                        List.of("Free Wi-Fi", "Air conditioning", "Flat-screen TV", "Work desk")),
                new Sample("102", "Standard Room", "4500.00", 2, RoomStatus.MAINTENANCE,
                        "A standard double room on the first floor. Currently closed for refurbishment.",
                        BASIC),
                new Sample("201", "Premium Room", "7500.00", 3, RoomStatus.ACTIVE,
                        "A larger room with a king bed, a sitting area and a view over the grounds. "
                                + "Breakfast is included for every guest.",
                        List.of("Free Wi-Fi", "Air conditioning", "Flat-screen TV", "Breakfast included", "Mini fridge")),
                new Sample("202", "Premium Room", "7800.00", 3, RoomStatus.ACTIVE,
                        "A premium room with extra space, soft lighting and a small private balcony.",
                        List.of("Free Wi-Fi", "Air conditioning", "Private balcony", "Breakfast included", "In-room safe")),
                new Sample("301", "Deluxe Room", "11000.00", 3, RoomStatus.ACTIVE,
                        "A spacious deluxe room with a king bed, a lounge corner and upgraded bathroom amenities. "
                                + "Guests can use the swimming pool and fitness center.",
                        List.of("Free Wi-Fi", "Air conditioning", "Flat-screen TV", "Swimming pool", "Fitness center", "Room service")),
                new Sample("302", "Deluxe Room", "11500.00", 4, RoomStatus.ACTIVE,
                        "A corner deluxe room on the third floor with a large balcony and room for a fourth guest.",
                        List.of("Free Wi-Fi", "Air conditioning", "Private balcony", "Mini fridge", "Room service", "Free parking")),
                new Sample("401", "Family Suite", "16500.00", 5, RoomStatus.ACTIVE,
                        "A two-bedroom suite with a living area, ideal for families. Includes breakfast, "
                                + "a mini fridge and a safe for valuables.",
                        List.of("Free Wi-Fi", "Air conditioning", "Flat-screen TV", "Breakfast included",
                                "Mini fridge", "In-room safe", "Free parking")),
                new Sample("402", "Family Suite", "18000.00", 6, RoomStatus.ACTIVE,
                        "Our largest suite: two bedrooms, a dining table, a private balcony and space for up to six guests.",
                        List.of("Free Wi-Fi", "Air conditioning", "Private balcony", "Swimming pool",
                                "Breakfast included", "Room service", "Free parking")));
    }
}
