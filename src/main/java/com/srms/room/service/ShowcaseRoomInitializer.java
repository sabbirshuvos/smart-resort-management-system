package com.srms.room.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.srms.room.repository.FacilityRepository;
import com.srms.room.repository.RoomCategoryRepository;
import com.srms.room.repository.RoomRepository;

/** Optional hosted demo. Keep production authentication and never mix samples with existing inventory. */
@Component
@Profile("prod")
@ConditionalOnProperty(name = "srms.showcase.enabled", havingValue = "true")
public class ShowcaseRoomInitializer implements ApplicationRunner {
    private static final String MARKER = "showcase_rooms_v1";
    private final JdbcTemplate db;
    private final RoomRepository rooms;
    private final RoomCategoryRepository categories;
    private final FacilityRepository facilities;

    public ShowcaseRoomInitializer(JdbcTemplate db, RoomRepository rooms,
                                   RoomCategoryRepository categories, FacilityRepository facilities) {
        this.db = db;
        this.rooms = rooms;
        this.categories = categories;
        this.facilities = facilities;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Serialize concurrent starts on the existing V1 metadata row.
        db.queryForObject("SELECT info_value FROM app_info WHERE info_key = 'project' FOR UPDATE", String.class);
        if (db.queryForObject("SELECT COUNT(*) FROM app_info WHERE info_key = ?", Integer.class, MARKER) > 0) {
            return;
        }
        DemoRoomSeeder.populateEmptyCatalogue(rooms, categories, facilities);
        // Also record a skipped non-empty catalogue. Never restore rooms deleted by an administrator.
        db.update("INSERT INTO app_info (info_key, info_value) VALUES (?, 'complete')", MARKER);
    }
}
