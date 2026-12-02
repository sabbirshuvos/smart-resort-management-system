package com.srms.resortservice.controller;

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
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.service.BookingService;
import com.srms.resortservice.dto.ServiceRequestForm;
import com.srms.resortservice.service.ResortServiceService;

import jakarta.validation.Valid;

/** Guest side of resort services: browse the catalogue, request during a stay, follow progress. */
@Controller
public class GuestServiceController {

    private final ResortServiceService services;
    private final BookingService bookingService;

    public GuestServiceController(ResortServiceService services, BookingService bookingService) {
        this.services = services;
        this.bookingService = bookingService;
    }

    @GetMapping("/guest/services")
    public String page(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) Long serviceItemId, Model model) {
        if (!model.containsAttribute("form")) {
            ServiceRequestForm form = new ServiceRequestForm();
            form.setServiceItemId(serviceItemId);
            model.addAttribute("form", form);
        }
        data(user, model);
        return "guest/services/index";
    }

    @PostMapping("/guest/services")
    public String request(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") ServiceRequestForm form,
                          BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            data(user, model);
            return "guest/services/index";
        }
        services.request(user.getId(), form);
        redirect.addFlashAttribute("successMessage", "Your request was sent to our team.");
        return "redirect:/guest/services";
    }

    @PostMapping("/guest/services/{id}/cancel")
    public String cancel(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        services.cancelByGuest(user.getId(), id);
        redirect.addFlashAttribute("successMessage", "Request cancelled.");
        return "redirect:/guest/services";
    }

    private void data(AppUserDetails user, Model model) {
        model.addAttribute("catalogue", services.activeCatalogue());
        model.addAttribute("myRequests", services.listForGuest(user.getId()));
        model.addAttribute("stays", bookingService.forGuestWithStatus(user.getId(), java.util.List.of(BookingStatus.CHECKED_IN)));
    }
}
