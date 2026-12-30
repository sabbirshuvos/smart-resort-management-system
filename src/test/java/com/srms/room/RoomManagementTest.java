package com.srms.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.srms.auth.security.AppUserDetails;
import com.srms.auth.security.CustomUserDetailsService;
import com.srms.booking.dto.BookingIntent;
import com.srms.room.dto.RoomCardView;
import com.srms.room.dto.RoomForm;
import com.srms.room.dto.RoomSearchCriteria;
import com.srms.room.entity.Facility;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomCategory;
import com.srms.room.entity.RoomStatus;
import com.srms.room.repository.FacilityRepository;
import com.srms.room.repository.RoomCategoryRepository;
import com.srms.room.repository.RoomRepository;
import com.srms.room.service.DemoRoomSeeder;
import com.srms.room.service.RoomBrowseService;
import com.srms.room.service.RoomService;
import com.srms.user.entity.Role;
import com.srms.user.entity.RoleName;
import com.srms.user.repository.RoleRepository;
import com.srms.user.service.UserService;

/** Room management (admin) and room browsing (public), through the real security chain and templates. */
@SpringBootTest(properties = "spring.profiles.active=test")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class RoomManagementTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static Path uploadDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws IOException {
        uploadDir = Files.createTempDirectory("srms-room-test");
        registry.add("srms.storage.upload-dir", uploadDir::toString);
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:srms_rooms_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RoomService roomService;
    @Autowired
    private RoomBrowseService browseService;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private RoomCategoryRepository categoryRepository;
    @Autowired
    private FacilityRepository facilityRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private CustomUserDetailsService userDetailsService;

    private RoomCategory standard;
    private RoomCategory deluxe;
    private Facility wifi;
    private Facility pool;

    @BeforeEach
    void seedReferenceData() {
        standard = categoryRepository.save(new RoomCategory("Standard Room", "Standard", 1));
        categoryRepository.save(new RoomCategory("Premium Room", "Premium", 2));
        deluxe = categoryRepository.save(new RoomCategory("Deluxe Room", "Deluxe", 3));
        categoryRepository.save(new RoomCategory("Family Suite", "Family", 4));

        for (String name : List.of("Free Wi-Fi", "Air conditioning", "Flat-screen TV", "Work desk", "Breakfast included",
                "Mini fridge", "Private balcony", "In-room safe", "Swimming pool", "Fitness center", "Room service",
                "Free parking")) {
            facilityRepository.save(new Facility(name, "bi-check2"));
        }
        wifi = facilityRepository.findAll().stream().filter(f -> f.getName().equals("Free Wi-Fi")).findFirst().orElseThrow();
        pool = facilityRepository.findAll().stream().filter(f -> f.getName().equals("Swimming pool")).findFirst().orElseThrow();

        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByName(roleName.name()).isEmpty()) {
                roleRepository.save(new Role(roleName));
            }
        }
    }

    private Long createRoom(String number, RoomCategory category, String price, int guests, RoomStatus status,
                            Facility... facilities) {
        RoomForm form = new RoomForm();
        form.setRoomNumber(number);
        form.setCategoryId(category.getId());
        form.setDescription("A comfortable room.");
        form.setPricePerNight(new BigDecimal(price));
        form.setMaxGuests(guests);
        form.setStatus(status);
        for (Facility f : facilities) {
            form.getFacilityIds().add(f.getId());
        }
        return roomService.create(form, List.of());
    }

    // ------------------------------------------------------------------ access control

    @Test
    void onlyAdminCanManageRooms() throws Exception {
        mockMvc.perform(get("/admin/rooms")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/admin/rooms").with(user("g@example.com").roles("GUEST"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/rooms/new").with(user("m@example.com").roles("MANAGER"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/rooms").with(csrf()).with(user("g@example.com").roles("GUEST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPagesRender() throws Exception {
        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE, wifi);

        mockMvc.perform(get("/admin/rooms").with(user("a@example.com").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("101")));
        mockMvc.perform(get("/admin/rooms/new").with(user("a@example.com").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/rooms/" + id).with(user("a@example.com").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/rooms/" + id + "/edit").with(user("a@example.com").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard").with(user("a@example.com").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/rooms/999999").with(user("a@example.com").roles("ADMIN"))).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ add, edit, duplicates, images

    @Test
    void adminCanAddRoomWithImage() throws Exception {
        MockMultipartFile image = new MockMultipartFile("images", "photo.png", "image/png", PNG);

        mockMvc.perform(multipart("/admin/rooms").file(image).with(csrf()).with(user("a@example.com").roles("ADMIN"))
                        .param("roomNumber", " 205 ")
                        .param("categoryId", deluxe.getId().toString())
                        .param("pricePerNight", "11000.00")
                        .param("maxGuests", "3")
                        .param("status", "ACTIVE")
                        .param("facilityIds", wifi.getId().toString(), pool.getId().toString())
                        .param("description", "Spacious room"))
                .andExpect(status().is3xxRedirection());

        Room saved = roomRepository.findAll().stream().filter(r -> r.getRoomNumber().equals("205")).findFirst().orElseThrow();
        assertThat(saved.getPricePerNight()).isEqualByComparingTo("11000.00");
        assertThat(saved.getFacilities()).hasSize(2);
        assertThat(saved.getImages()).hasSize(1);
        assertThat(saved.getImages().get(0).isPrimaryImage()).isTrue();
        assertThat(Files.exists(uploadDir.resolve("rooms").resolve(saved.getImages().get(0).getFileName()))).isTrue();
    }

    @Test
    void duplicateRoomNumberIsRejectedIgnoringCase() throws Exception {
        createRoom("A-101", standard, "4500.00", 2, RoomStatus.ACTIVE);

        mockMvc.perform(multipart("/admin/rooms").with(csrf()).with(user("a@example.com").roles("ADMIN"))
                        .param("roomNumber", "a-101")
                        .param("categoryId", standard.getId().toString())
                        .param("pricePerNight", "5000")
                        .param("maxGuests", "2")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("roomForm", "roomNumber"));
        assertThat(roomRepository.findAll()).hasSize(1);
    }

    @Test
    void invalidPriceAndCapacityAreRejected() throws Exception {
        mockMvc.perform(multipart("/admin/rooms").with(csrf()).with(user("a@example.com").roles("ADMIN"))
                        .param("roomNumber", "301")
                        .param("categoryId", standard.getId().toString())
                        .param("pricePerNight", "-5")
                        .param("maxGuests", "50")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("roomForm", "pricePerNight", "maxGuests"));
        assertThat(roomRepository.count()).isZero();
    }

    @Test
    void fileThatIsNotAnImageIsRejectedAndNothingIsSaved() throws Exception {
        MockMultipartFile fake = new MockMultipartFile("images", "photo.png", "image/png",
                "not really an image".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/admin/rooms").file(fake).with(csrf()).with(user("a@example.com").roles("ADMIN"))
                        .param("roomNumber", "310")
                        .param("categoryId", standard.getId().toString())
                        .param("pricePerNight", "5000")
                        .param("maxGuests", "2")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("roomForm"));
        assertThat(roomRepository.count()).isZero();
    }

    @Test
    void adminCanEditRoomAndChangeFacilities() throws Exception {
        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE, wifi);

        mockMvc.perform(multipart("/admin/rooms/" + id).with(csrf()).with(user("a@example.com").roles("ADMIN"))
                        .param("roomNumber", "101")
                        .param("categoryId", deluxe.getId().toString())
                        .param("pricePerNight", "9000.50")
                        .param("maxGuests", "4")
                        .param("status", "MAINTENANCE")
                        .param("facilityIds", pool.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/rooms/" + id));

        Room updated = roomRepository.findById(id).orElseThrow();
        assertThat(updated.getCategory().getName()).isEqualTo("Deluxe Room");
        assertThat(updated.getPricePerNight()).isEqualByComparingTo("9000.50");
        assertThat(updated.getStatus()).isEqualTo(RoomStatus.MAINTENANCE);
        assertThat(updated.getFacilities()).extracting(Facility::getName).containsExactly("Swimming pool");
    }

    // ------------------------------------------------------------------ deactivate / activate and public visibility

    @Test
    void deactivatedRoomDisappearsFromWebsiteAndCanBeReactivated() throws Exception {
        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE);

        mockMvc.perform(get("/rooms/" + id)).andExpect(status().isOk());
        assertThat(browseService.search(new RoomSearchCriteria(), 0).getContent()).hasSize(1);

        mockMvc.perform(post("/admin/rooms/" + id + "/deactivate").with(csrf()).with(user("a@example.com").roles("ADMIN")))
                .andExpect(status().is3xxRedirection());

        assertThat(roomRepository.findById(id).orElseThrow().getStatus()).isEqualTo(RoomStatus.INACTIVE);
        mockMvc.perform(get("/rooms/" + id)).andExpect(status().isNotFound());
        assertThat(browseService.search(new RoomSearchCriteria(), 0).getContent()).isEmpty();

        mockMvc.perform(post("/admin/rooms/" + id + "/activate").with(csrf()).with(user("a@example.com").roles("ADMIN")))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/rooms/" + id)).andExpect(status().isOk());
    }

    @Test
    void maintenanceRoomsAreNotShownPublicly() {
        createRoom("101", standard, "4500.00", 2, RoomStatus.MAINTENANCE);
        createRoom("102", standard, "4600.00", 2, RoomStatus.ACTIVE);

        List<RoomCardView> rooms = browseService.search(new RoomSearchCriteria(), 0).getContent();

        assertThat(rooms).extracting(RoomCardView::roomNumber).containsExactly("102");
    }

    // ------------------------------------------------------------------ public search

    @Test
    void searchFiltersByGuestsCategoryPriceAndFacilities() {
        createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE, wifi);
        createRoom("301", deluxe, "11000.00", 4, RoomStatus.ACTIVE, wifi, pool);
        createRoom("302", deluxe, "12000.00", 3, RoomStatus.ACTIVE, wifi);

        RoomSearchCriteria byGuests = new RoomSearchCriteria();
        byGuests.setGuests(4);
        assertThat(browseService.search(byGuests, 0).getContent()).extracting(RoomCardView::roomNumber).containsExactly("301");

        RoomSearchCriteria byCategory = new RoomSearchCriteria();
        byCategory.setCategoryId(deluxe.getId());
        assertThat(browseService.search(byCategory, 0).getContent()).extracting(RoomCardView::roomNumber)
                .containsExactly("301", "302");

        RoomSearchCriteria byPrice = new RoomSearchCriteria();
        byPrice.setMaxPrice(new BigDecimal("5000"));
        assertThat(browseService.search(byPrice, 0).getContent()).extracting(RoomCardView::roomNumber).containsExactly("101");

        RoomSearchCriteria byFacilities = new RoomSearchCriteria();
        byFacilities.setFacilityIds(List.of(wifi.getId(), pool.getId()));
        assertThat(browseService.search(byFacilities, 0).getContent()).extracting(RoomCardView::roomNumber).containsExactly("301");

        RoomSearchCriteria expensiveFirst = new RoomSearchCriteria();
        expensiveFirst.setSort("price_desc");
        assertThat(browseService.search(expensiveFirst, 0).getContent()).extracting(RoomCardView::roomNumber)
                .containsExactly("302", "301", "101");
    }

    @Test
    void searchShowsEstimatedTotalForValidDates() {
        createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE);
        RoomSearchCriteria criteria = new RoomSearchCriteria();
        criteria.setCheckIn(LocalDate.now().plusDays(10));
        criteria.setCheckOut(LocalDate.now().plusDays(13));

        assertThat(criteria.validateDates(LocalDate.now())).isNull();
        RoomCardView card = browseService.search(criteria, 0).getContent().get(0);

        assertThat(card.nights()).isEqualTo(3);
        assertThat(card.estimatedTotal()).isEqualByComparingTo("13500.00");
    }

    @Test
    void dateValidationRules() {
        LocalDate today = LocalDate.now();
        RoomSearchCriteria c = new RoomSearchCriteria();
        assertThat(c.validateDates(today)).isNull();

        c.setCheckIn(today.plusDays(2));
        assertThat(c.validateDates(today)).isNotNull();            // only one date
        c.setCheckOut(today.plusDays(2));
        assertThat(c.validateDates(today)).isNotNull();            // same day
        c.setCheckIn(today.minusDays(1));
        c.setCheckOut(today.plusDays(2));
        assertThat(c.validateDates(today)).isNotNull();            // in the past
        c.setCheckIn(today.plusDays(1));
        c.setCheckOut(today.plusDays(40));
        assertThat(c.validateDates(today)).isNotNull();            // longer than 30 nights
        c.setCheckOut(today.plusDays(4));
        assertThat(c.validateDates(today)).isNull();
        assertThat(c.nights()).isEqualTo(3);
    }

    @Test
    void stayEstimateMatchesBookingWithServiceBeforeTax() throws Exception {
        mockMvc.perform(get("/rooms/estimate").param("rate", "4500.00").param("nights", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(9000.0))
                .andExpect(jsonPath("$.serviceCharge").value(450.0))
                .andExpect(jsonPath("$.tax").value(945.0))
                .andExpect(jsonPath("$.total").value(10395.0));
    }

    @Test
    void stayEstimateRejectsInvalidRatesAndDates() throws Exception {
        for (String price : List.of("0", "-1", "12.345", "1e999999", "10000000", "NaN")) {
            mockMvc.perform(get("/rooms/estimate").param("rate", price).param("nights", "2"))
                    .andExpect(status().isBadRequest());
        }
        for (String nights : List.of("0", "-1", "31")) {
            mockMvc.perform(get("/rooms/estimate").param("rate", "200").param("nights", nights))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void publicPagesRenderWithAndWithoutData() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/rooms")).andExpect(status().isOk());

        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE, wifi);
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("Room 101")));
        mockMvc.perform(get("/rooms")).andExpect(status().isOk()).andExpect(content().string(containsString("Room 101")));
        mockMvc.perform(get("/rooms/" + id)).andExpect(status().isOk()).andExpect(content().string(containsString("Free Wi-Fi")));
        mockMvc.perform(get("/rooms").param("checkIn", LocalDate.now().plusDays(5).toString())
                        .param("checkOut", LocalDate.now().plusDays(7).toString()).param("guests", "2"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/rooms/999999")).andExpect(status().isNotFound());
    }

    @Test
    void badDatesAreReportedWithoutBreakingThePage() throws Exception {
        createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE);

        mockMvc.perform(get("/rooms").param("checkIn", "not-a-date"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("dateError"));
        mockMvc.perform(get("/rooms").param("checkIn", LocalDate.now().plusDays(5).toString())
                        .param("checkOut", LocalDate.now().plusDays(3).toString()))
                .andExpect(status().isOk()).andExpect(model().attributeExists("dateError"));
    }

    // ------------------------------------------------------------------ booking gate

    @Test
    void signedOutVisitorMustSignInBeforeBooking() throws Exception {
        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE);

        mockMvc.perform(get("/book").param("roomId", id.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?booking"))
                .andExpect(request().sessionAttribute(BookingIntent.SESSION_KEY, new BookingIntent(id, null, null, null)));
        mockMvc.perform(get("/book").param("roomId", "999999")).andExpect(status().isNotFound());
    }

    @Test
    void guestContinuesToTheRoomAfterSigningIn() throws Exception {
        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE);
        userService.createUser("Guest One", "guest@example.com", "Secret123", RoleName.GUEST, false);
        LocalDate in = LocalDate.now().plusDays(5);
        LocalDate out = LocalDate.now().plusDays(7);
        BookingIntent intent = new BookingIntent(id, in, out, 2);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(BookingIntent.SESSION_KEY, intent);

        mockMvc.perform(post("/login").with(csrf()).session(session)
                        .param("email", "guest@example.com").param("password", "Secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(intent.targetPath()));
        assertThat(intent.targetPath()).startsWith("/guest/bookings/new").contains("roomId=" + id).contains("checkIn=" + in);
    }

    @Test
    void nonGuestAccountsCannotBook() throws Exception {
        Long id = createRoom("101", standard, "4500.00", 2, RoomStatus.ACTIVE);
        userService.createUser("Admin User", "admin@example.com", "Secret123", RoleName.ADMIN, false);
        AppUserDetails admin = userDetailsService.loadAppUser("admin@example.com");

        mockMvc.perform(get("/book").param("roomId", id.toString()).with(user(admin)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms/" + id));
    }

    // ------------------------------------------------------------------ demo data

    @Test
    void sampleCataloguePublishesSevenRoomsAndExcludes102() throws Exception {
        new DemoRoomSeeder(roomRepository, categoryRepository, facilityRepository).run(null);
        RoomSearchCriteria stay = new RoomSearchCriteria();
        stay.setCheckIn(LocalDate.now().plusDays(2));
        stay.setCheckOut(LocalDate.now().plusDays(4));
        assertThat(browseService.search(stay, 0).getContent()).extracting(RoomCardView::roomNumber)
                .containsExactlyInAnyOrder("101", "201", "202", "301", "302", "401", "402");
        stay.setGuests(6);
        assertThat(browseService.search(stay, 0).getContent()).extracting(RoomCardView::roomNumber)
                .containsExactly("402");
        Long inactiveId = roomRepository.findAll().stream().filter(r -> "102".equals(r.getRoomNumber()))
                .findFirst().orElseThrow().getId();
        mockMvc.perform(get("/rooms/" + inactiveId)).andExpect(status().isNotFound());
        mockMvc.perform(get("/book").param("roomId", inactiveId.toString())).andExpect(status().isNotFound());
    }

    @Test
    void sampleCatalogueDoesNotChangeExistingInventory() {
        createRoom("A12", standard, "3200.00", 2, RoomStatus.ACTIVE);
        new DemoRoomSeeder(roomRepository, categoryRepository, facilityRepository).run(null);
        assertThat(roomRepository.findAll()).extracting(Room::getRoomNumber).containsExactly("A12");
    }

    @Test
    void demoSeederCreatesEightRoomsOnlyOnce() {
        DemoRoomSeeder seeder = new DemoRoomSeeder(roomRepository, categoryRepository, facilityRepository);

        seeder.run(null);
        seeder.run(null);

        assertThat(roomRepository.count()).isEqualTo(8);
        assertThat(roomRepository.findAll().stream().filter(r -> r.getStatus() == RoomStatus.MAINTENANCE)).hasSize(1);
    }
}
