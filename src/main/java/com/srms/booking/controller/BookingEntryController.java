package com.srms.booking.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.auth.security.AppUserDetails;
import com.srms.booking.dto.BookingIntent;
import com.srms.room.service.RoomBrowseService;
import com.srms.user.entity.RoleName;

import jakarta.servlet.http.HttpSession;

/**
 * Entry point of every "Book now" button. Booking needs a guest account, so a signed-out visitor
 * is sent to the login page and brought back here afterwards.
 */
@Controller
public class BookingEntryController {

    private final RoomBrowseService browseService;

    public BookingEntryController(RoomBrowseService browseService) {
        this.browseService = browseService;
    }

    @GetMapping("/book")
    public String book(@RequestParam Long roomId,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
                       @RequestParam(required = false) Integer guests,
                       @AuthenticationPrincipal AppUserDetails user,
                       HttpSession session, RedirectAttributes redirectAttributes) {

        browseService.getActiveRoom(roomId);   // 404 for unknown or inactive rooms
        BookingIntent intent = new BookingIntent(roomId, checkIn, checkOut, guests);

        if (user == null) {
            session.setAttribute(BookingIntent.SESSION_KEY, intent);
            return "redirect:/login?booking";
        }
        if (user.getRoleName() != RoleName.GUEST) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only guest accounts can make bookings.");
            return "redirect:/rooms/" + roomId;
        }
        return "redirect:" + intent.targetPath();
    }
}
