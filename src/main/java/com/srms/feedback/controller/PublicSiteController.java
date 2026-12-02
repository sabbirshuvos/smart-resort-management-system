package com.srms.feedback.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.common.web.PageNav;
import com.srms.feedback.dto.ContactForm;
import com.srms.feedback.dto.ReviewView;
import com.srms.feedback.service.FeedbackService;
import com.srms.resortservice.service.ResortServiceService;

import jakarta.validation.Valid;

/** Remaining public pages: about, services, published reviews and the contact form. */
@Controller
public class PublicSiteController {

    private final FeedbackService feedback;
    private final ResortServiceService resortServices;

    public PublicSiteController(FeedbackService feedback, ResortServiceService resortServices) {
        this.feedback = feedback;
        this.resortServices = resortServices;
    }

    @GetMapping("/about")
    public String about() {
        return "public/about";
    }

    @GetMapping("/services")
    public String services(Model model) {
        model.addAttribute("items", resortServices.activeCatalogue());
        return "public/services";
    }

    @GetMapping("/reviews")
    public String reviews(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<ReviewView> reviews = feedback.publicReviews(page);
        model.addAttribute("reviews", reviews);
        model.addAttribute("average", feedback.averageRating());
        model.addAttribute("count", feedback.publishedCount());
        model.addAttribute("distribution", feedback.ratingDistribution());
        model.addAttribute("pageNav", PageNav.of(reviews, p -> "/reviews?page=" + p));
        return "public/reviews";
    }

    @GetMapping("/contact")
    public String contact(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new ContactForm());
        }
        return "public/contact";
    }

    @PostMapping("/contact")
    public String send(@Valid @ModelAttribute("form") ContactForm form, BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "public/contact";
        }
        feedback.submitContact(form);
        redirect.addFlashAttribute("successMessage", "Thank you. Your message was sent and we'll reply by email.");
        return "redirect:/contact";
    }
}
