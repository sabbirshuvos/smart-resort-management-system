package com.srms.booking.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.auth.security.AppUserDetails;
import com.srms.billing.service.InvoiceService;
import com.srms.booking.dto.BookingForm;
import com.srms.booking.dto.BookingView;
import com.srms.booking.service.AvailabilityService;
import com.srms.booking.service.BookingService;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.web.PageNav;
import com.srms.room.dto.RoomDetailView;
import com.srms.room.service.RoomBrowseService;

import jakarta.validation.Valid;

/** A guest's own bookings: request a stay, see history, cancel. Every lookup is limited to the signed-in guest. */
@Controller
public class GuestBookingController {

    private final BookingService bookingService;
    private final RoomBrowseService roomBrowseService;
    private final AvailabilityService availabilityService;
    private final InvoiceService invoiceService;

    public GuestBookingController(BookingService bookingService, RoomBrowseService roomBrowseService,
                                  AvailabilityService availabilityService, InvoiceService invoiceService) {
        this.bookingService = bookingService;
        this.roomBrowseService = roomBrowseService;
        this.availabilityService = availabilityService;
        this.invoiceService = invoiceService;
    }

    @GetMapping("/guest/bookings")
    public String history(@AuthenticationPrincipal AppUserDetails user, @RequestParam(defaultValue = "0") int page, Model model) {
        Page<BookingView> bookings = bookingService.listForGuest(user.getId(), page);
        model.addAttribute("bookings", bookings);
        model.addAttribute("pageNav", PageNav.of(bookings, p -> "/guest/bookings?page=" + p));
        return "guest/bookings/list";
    }

    @GetMapping("/guest/bookings/new")
    public String newBooking(@RequestParam Long roomId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
                             @RequestParam(required = false) Integer guests, Model model) {
        BookingForm form = new BookingForm();
        form.setRoomId(roomId);
        form.setCheckIn(checkIn);
        form.setCheckOut(checkOut);
        form.setGuests(guests == null ? 1 : guests);
        model.addAttribute("form", form);
        prepare(model, form);
        return "guest/bookings/form";
    }

    @PostMapping("/guest/bookings")
    public String create(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") BookingForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                Long id = bookingService.create(user.getId(), form);
                redirect.addFlashAttribute("successMessage", "Booking request sent. We'll confirm it shortly.");
                return "redirect:/guest/bookings/" + id;
            } catch (BusinessRuleException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        prepare(model, form);
        return "guest/bookings/form";
    }

    @GetMapping("/guest/bookings/{id}")
    public String details(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        BookingView booking = bookingService.getForGuest(user.getId(), id);
        model.addAttribute("booking", booking);
        model.addAttribute("invoice", invoiceService.findByBookingForGuest(user.getId(), id).orElse(null));
        return "guest/bookings/detail";
    }

    @PostMapping("/guest/bookings/{id}/cancel")
    public String cancel(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id,
                         @RequestParam(required = false) String reason, RedirectAttributes redirect) {
        bookingService.cancelByGuest(user.getId(), id, reason);
        redirect.addFlashAttribute("successMessage", "Your booking was cancelled.");
        return "redirect:/guest/bookings/" + id;
    }

    /** Room summary, night count, availability and a price estimate for the form page. */
    private void prepare(Model model, BookingForm form) {
        RoomDetailView room = roomBrowseService.getActiveRoom(form.getRoomId());
        model.addAttribute("room", room);
        model.addAttribute("today", LocalDate.now());
        LocalDate in = form.getCheckIn();
        LocalDate out = form.getCheckOut();
        if (in != null && out != null && out.isAfter(in)) {
            long nights = ChronoUnit.DAYS.between(in, out);
            model.addAttribute("nights", nights);
            model.addAttribute("available", availabilityService.isAvailable(room.id(), in, out));
            model.addAttribute("estimate", invoiceService.estimate(room.pricePerNight().multiply(BigDecimal.valueOf(nights))));
        }
    }
}
