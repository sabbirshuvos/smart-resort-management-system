package com.srms.feedback.controller;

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
import com.srms.feedback.dto.ComplaintForm;
import com.srms.feedback.dto.ReviewForm;
import com.srms.feedback.entity.ComplaintCategory;
import com.srms.feedback.service.FeedbackService;

import jakarta.validation.Valid;

/** Guest reviews and complaints. Ownership is checked in FeedbackService. */
@Controller
public class GuestFeedbackController {

    private final FeedbackService feedback;
    private final BookingService bookingService;

    public GuestFeedbackController(FeedbackService feedback, BookingService bookingService) {
        this.feedback = feedback;
        this.bookingService = bookingService;
    }

    @GetMapping("/guest/reviews")
    public String reviews(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) Long bookingId, Model model) {
        if (!model.containsAttribute("form")) {
            ReviewForm form = new ReviewForm();
            form.setBookingId(bookingId);
            model.addAttribute("form", form);
        }
        reviewData(user, model);
        return "guest/feedback/reviews";
    }

    @PostMapping("/guest/reviews")
    public String submitReview(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") ReviewForm form,
                               BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            reviewData(user, model);
            return "guest/feedback/reviews";
        }
        feedback.submitReview(user.getId(), form);
        redirect.addFlashAttribute("successMessage", "Thank you for your review.");
        return "redirect:/guest/reviews";
    }

    @GetMapping("/guest/complaints")
    public String complaints(@AuthenticationPrincipal AppUserDetails user, Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new ComplaintForm());
        }
        complaintData(user, model);
        return "guest/feedback/complaints";
    }

    @PostMapping("/guest/complaints")
    public String submitComplaint(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") ComplaintForm form,
                                  BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            complaintData(user, model);
            return "guest/feedback/complaints";
        }
        Long id = feedback.submitComplaint(user.getId(), form);
        redirect.addFlashAttribute("successMessage", "Your complaint was received. We will respond as soon as possible.");
        return "redirect:/guest/complaints/" + id;
    }

    @GetMapping("/guest/complaints/{id}")
    public String complaint(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        model.addAttribute("complaint", feedback.complaintOfGuest(user.getId(), id));
        return "guest/feedback/complaint-detail";
    }

    private void reviewData(AppUserDetails user, Model model) {
        model.addAttribute("reviewable", feedback.reviewableStays(user.getId()));
        model.addAttribute("myReviews", feedback.reviewsOfGuest(user.getId()));
    }

    private void complaintData(AppUserDetails user, Model model) {
        model.addAttribute("categories", ComplaintCategory.values());
        model.addAttribute("myComplaints", feedback.complaintsOfGuest(user.getId()));
        model.addAttribute("stays", bookingService.forGuestWithStatus(user.getId(),
                java.util.List.of(BookingStatus.CHECKED_IN, BookingStatus.CHECKED_OUT)));
    }
}
