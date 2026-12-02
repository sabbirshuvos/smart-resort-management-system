package com.srms.room.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.booking.service.AvailabilityService;
import com.srms.common.web.PageNav;
import com.srms.room.dto.RoomCardView;
import com.srms.room.dto.RoomDetailView;
import com.srms.room.dto.RoomSearchCriteria;
import com.srms.room.service.RoomBrowseService;

/** Public room browsing: search results and room details. Open to everyone. */
@Controller
public class PublicRoomController {

    private final RoomBrowseService browseService;
    private final AvailabilityService availabilityService;
    private final boolean bookingEnabled;

    public PublicRoomController(RoomBrowseService browseService, AvailabilityService availabilityService,
                                @Value("${srms.booking.enabled:true}") boolean bookingEnabled) {
        this.browseService = browseService;
        this.availabilityService = availabilityService;
        this.bookingEnabled = bookingEnabled;
    }

    @GetMapping("/rooms")
    public String search(@ModelAttribute("criteria") RoomSearchCriteria criteria, BindingResult binding,
                         @RequestParam(defaultValue = "0") int page, Model model) {
        checkDates(criteria, binding, model);

        Page<RoomCardView> rooms = browseService.search(criteria, page);
        model.addAttribute("rooms", rooms);
        model.addAttribute("pageNav", PageNav.of(rooms, p -> searchUrl(criteria, p)));
        model.addAttribute("nights", criteria.nights());
        model.addAttribute("categories", browseService.categories());
        model.addAttribute("facilityOptions", browseService.facilitiesInUse());
        model.addAttribute("today", LocalDate.now());
        return "public/rooms";
    }

    @GetMapping("/rooms/{id}")
    public String details(@PathVariable Long id, @ModelAttribute("criteria") RoomSearchCriteria criteria,
                          BindingResult binding, Model model) {
        checkDates(criteria, binding, model);

        RoomDetailView room = browseService.getActiveRoom(id);
        Integer nights = criteria.nights();
        model.addAttribute("room", room);
        model.addAttribute("similarRooms", browseService.similarRooms(id, room.categoryId(), 3));
        model.addAttribute("nights", nights);
        model.addAttribute("estimatedTotal", nights == null ? null : room.pricePerNight().multiply(java.math.BigDecimal.valueOf(nights)));
        model.addAttribute("tooManyGuests", criteria.getGuests() != null && criteria.getGuests() > room.maxGuests());
        model.addAttribute("bookingEnabled", bookingEnabled);
        model.addAttribute("available", nights == null ? null
                : availabilityService.isAvailable(id, criteria.getCheckIn(), criteria.getCheckOut()));
        model.addAttribute("today", LocalDate.now());
        return "public/room-detail";
    }

    /** Invalid or unparsable dates are reported and then ignored, so the page still shows rooms. */
    private static void checkDates(RoomSearchCriteria criteria, BindingResult binding, Model model) {
        String error = binding.hasErrors() ? "Please enter valid dates." : criteria.validateDates(LocalDate.now());
        if (error != null) {
            model.addAttribute("dateError", error);
            criteria.clearDates();
        }
    }

    private static String searchUrl(RoomSearchCriteria c, int page) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/rooms");
        if (c.getCheckIn() != null && c.getCheckOut() != null) {
            builder.queryParam("checkIn", c.getCheckIn()).queryParam("checkOut", c.getCheckOut());
        }
        if (c.getGuests() != null) {
            builder.queryParam("guests", c.getGuests());
        }
        if (c.getCategoryId() != null) {
            builder.queryParam("categoryId", c.getCategoryId());
        }
        if (c.getMinPrice() != null) {
            builder.queryParam("minPrice", c.getMinPrice().toPlainString());
        }
        if (c.getMaxPrice() != null) {
            builder.queryParam("maxPrice", c.getMaxPrice().toPlainString());
        }
        c.getFacilityIds().forEach(id -> builder.queryParam("facilityIds", id));
        if (StringUtils.hasText(c.getSort())) {
            builder.queryParam("sort", c.getSort());
        }
        if (page > 0) {
            builder.queryParam("page", page);
        }
        return builder.build().encode().toUriString();
    }
}
