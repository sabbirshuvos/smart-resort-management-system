
package com.srms.booking.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.auth.security.AppUserDetails;
import com.srms.billing.service.InvoiceService;
import com.srms.booking.dto.BookingFilter;
import com.srms.booking.dto.BookingView;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.service.BookingService;
import com.srms.common.web.PageNav;

@Controller
public class AdminBookingController {

    private final BookingService bookingService;
    private final InvoiceService invoiceService;

    public AdminBookingController(
            BookingService bookingService,
            InvoiceService invoiceService) {
        this.bookingService = bookingService;
        this.invoiceService = invoiceService;
    }

    @GetMapping("/admin/bookings")
    public String list(
            @ModelAttribute("filter") BookingFilter filter,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Page<BookingView> bookings = bookingService.search(filter, page);

        model.addAttribute("bookings", bookings);
        model.addAttribute("statuses", BookingStatus.values());

        var counts = bookingService.countsByStatus();

        model.addAttribute("pendingCount",
                counts.getOrDefault(BookingStatus.PENDING, 0L));

        model.addAttribute("confirmedCount",
                counts.getOrDefault(BookingStatus.CONFIRMED, 0L));

        model.addAttribute("checkedInCount",
                counts.getOrDefault(BookingStatus.CHECKED_IN, 0L));

        model.addAttribute("cancelledRejectedCount",
                counts.getOrDefault(BookingStatus.CANCELLED, 0L)
                + counts.getOrDefault(BookingStatus.REJECTED, 0L));

        model.addAttribute("pageNav", PageNav.of(bookings, p -> {
            UriComponentsBuilder b = UriComponentsBuilder
                    .fromPath("/admin/bookings")
                    .queryParam("page", p);

            if (filter.getStatus() != null) {
                b.queryParam("status", filter.getStatus());
            }

            if (filter.getQ() != null && !filter.getQ().isBlank()) {
                b.queryParam("q", filter.getQ());
            }

            if (filter.getFrom() != null) {
                b.queryParam("from", filter.getFrom());
            }

            if (filter.getTo() != null) {
                b.queryParam("to", filter.getTo());
            }

            return b.build().encode().toUriString();
        }));

        return "admin/bookings/list";
    }

    @GetMapping("/admin/bookings/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("booking", bookingService.get(id));
        model.addAttribute("invoice",
                invoiceService.findByBooking(id).orElse(null));

        return "admin/bookings/detail";
    }

    @PostMapping("/admin/bookings/{id}/approve")
    public String approve(
            @PathVariable Long id,
            @RequestParam(required = false) String note,
            @AuthenticationPrincipal AppUserDetails user,
            RedirectAttributes redirect) {

        bookingService.approve(id, user.getId(), note);
        redirect.addFlashAttribute(
                "successMessage",
                "Booking confirmed and invoice issued.");

        return "redirect:/admin/bookings/" + id;
    }

    @PostMapping("/admin/bookings/{id}/reject")
    public String reject(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal AppUserDetails user,
            RedirectAttributes redirect) {

        bookingService.reject(id, user.getId(), reason);
        redirect.addFlashAttribute(
                "successMessage",
                "Booking rejected.");

        return "redirect:/admin/bookings/" + id;
    }

    @PostMapping("/admin/bookings/{id}/cancel")
    public String cancel(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            RedirectAttributes redirect) {

        bookingService.cancelByStaff(id, reason);
        redirect.addFlashAttribute(
                "successMessage",
                "Booking cancelled. Any invoice was voided.");

        return "redirect:/admin/bookings/" + id;
    }

    @PostMapping("/admin/bookings/{id}/check-in")
    public String checkIn(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        bookingService.checkIn(id);
        redirect.addFlashAttribute("successMessage", "Guest checked in.");

        return "redirect:/admin/bookings/" + id;
    }

    @PostMapping("/admin/bookings/{id}/check-out")
    public String checkOut(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        bookingService.checkOut(id);
        redirect.addFlashAttribute("successMessage", "Guest checked out.");

        return "redirect:/admin/bookings/" + id;
    }
}
