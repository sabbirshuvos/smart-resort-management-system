package com.srms.feedback.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.auth.security.AppUserDetails;
import com.srms.common.web.PageNav;
import com.srms.employee.service.DepartmentService;
import com.srms.feedback.dto.ComplaintView;
import com.srms.feedback.entity.ComplaintStatus;
import com.srms.feedback.entity.ReviewStatus;
import com.srms.feedback.service.FeedbackService;
import com.srms.user.entity.RoleName;

/**
 * Staff side of feedback. Admin manages reviews, complaints (all) and contact messages;
 * a Manager handles the complaints assigned to their department.
 */
@Controller
public class StaffFeedbackController {

    private final FeedbackService feedback;
    private final DepartmentService departmentService;

    public StaffFeedbackController(FeedbackService feedback, DepartmentService departmentService) {
        this.feedback = feedback;
        this.departmentService = departmentService;
    }

    private static String base(AppUserDetails user) {
        return user.getRoleName() == RoleName.ADMIN ? "/admin/complaints" : "/manager/complaints";
    }

    // ---- reviews (Admin)

    @GetMapping("/admin/reviews")
    public String reviews(@RequestParam(defaultValue = "0") int page, Model model) {
        var reviews = feedback.allReviews(page);
        model.addAttribute("reviews", reviews);
        model.addAttribute("pageNav", PageNav.of(reviews, p -> "/admin/reviews?page=" + p));
        model.addAttribute("average", feedback.averageRating());
        model.addAttribute("count", feedback.publishedCount());
        return "admin/feedback/reviews";
    }

    @PostMapping("/admin/reviews/{id}/visibility")
    public String visibility(@PathVariable Long id, @RequestParam ReviewStatus status, RedirectAttributes redirect) {
        feedback.setReviewStatus(id, status);
        redirect.addFlashAttribute("successMessage", status == ReviewStatus.HIDDEN ? "Review hidden from the public page." : "Review published.");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/admin/reviews/{id}/reply")
    public String reply(@PathVariable Long id, @RequestParam(required = false) String reply, RedirectAttributes redirect) {
        feedback.replyToReview(id, reply);
        redirect.addFlashAttribute("successMessage", "Reply saved.");
        return "redirect:/admin/reviews";
    }

    // ---- complaints (Admin and Manager)

    @GetMapping({"/admin/complaints", "/manager/complaints"})
    public String complaints(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) ComplaintStatus status,
                             @RequestParam(defaultValue = "0") int page, Model model) {
        Page<ComplaintView> complaints = feedback.searchComplaints(user.getId(), user.getRoleName(), status, page);
        model.addAttribute("complaints", complaints);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("base", base(user));
        model.addAttribute("pageNav", PageNav.of(complaints, p -> {
            UriComponentsBuilder b = UriComponentsBuilder.fromPath(base(user)).queryParam("page", p);
            if (status != null) {
                b.queryParam("status", status);
            }
            return b.build().encode().toUriString();
        }));
        return "admin/feedback/complaints";
    }

    @GetMapping({"/admin/complaints/{id}", "/manager/complaints/{id}"})
    public String complaint(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        model.addAttribute("complaint", feedback.getComplaint(user.getId(), user.getRoleName(), id));
        model.addAttribute("base", base(user));
        model.addAttribute("isAdmin", user.getRoleName() == RoleName.ADMIN);
        if (user.getRoleName() == RoleName.ADMIN) {
            model.addAttribute("departments", departmentService.listActive());
        }
        return "admin/feedback/complaint-detail";
    }

    @PostMapping("/admin/complaints/{id}/assign")
    public String assign(@PathVariable Long id, @RequestParam Long departmentId, RedirectAttributes redirect) {
        feedback.assignComplaint(id, departmentId);
        redirect.addFlashAttribute("successMessage", "Complaint assigned to the department.");
        return "redirect:/admin/complaints/" + id;
    }

    @PostMapping({"/admin/complaints/{id}/resolve", "/manager/complaints/{id}/resolve"})
    public String resolve(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, @RequestParam String response,
                          RedirectAttributes redirect) {
        feedback.resolveComplaint(user.getId(), user.getRoleName(), id, response);
        redirect.addFlashAttribute("successMessage", "Response sent to the guest.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping("/admin/complaints/{id}/close")
    public String close(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        feedback.closeComplaint(id, user.getId());
        redirect.addFlashAttribute("successMessage", "Complaint closed.");
        return "redirect:/admin/complaints/" + id;
    }

    // ---- contact messages (Admin)

    @GetMapping("/admin/messages")
    public String messages(@RequestParam(defaultValue = "0") int page, Model model) {
        var messages = feedback.messages(page);
        model.addAttribute("messages", messages);
        model.addAttribute("pageNav", PageNav.of(messages, p -> "/admin/messages?page=" + p));
        return "admin/feedback/messages";
    }

    @PostMapping("/admin/messages/{id}/handled")
    public String handled(@PathVariable Long id, @RequestParam boolean handled, RedirectAttributes redirect) {
        feedback.setMessageHandled(id, handled);
        redirect.addFlashAttribute("successMessage", handled ? "Marked as handled." : "Marked as unhandled.");
        return "redirect:/admin/messages";
    }
}
