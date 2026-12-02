package com.srms.notification.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.auth.security.AppUserDetails;
import com.srms.notification.dto.AnnouncementForm;
import com.srms.notification.entity.AnnouncementAudience;
import com.srms.notification.service.AnnouncementService;

import jakarta.validation.Valid;

/** Admin: post, edit, hide and publish announcements. */
@Controller
public class AdminAnnouncementController {

    private final AnnouncementService service;

    public AdminAnnouncementController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping("/admin/announcements")
    public String list(Model model) {
        model.addAttribute("announcements", service.all());
        return "admin/announcements/list";
    }

    @GetMapping("/admin/announcements/new")
    public String newForm(Model model) {
        model.addAttribute("form", new AnnouncementForm());
        model.addAttribute("audiences", AnnouncementAudience.values());
        model.addAttribute("editId", null);
        return "admin/announcements/form";
    }

    @PostMapping("/admin/announcements")
    public String create(@Valid @ModelAttribute("form") AnnouncementForm form, BindingResult binding,
                         @AuthenticationPrincipal AppUserDetails user, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("audiences", AnnouncementAudience.values());
            return "admin/announcements/form";
        }
        service.create(form, user.getId());
        redirect.addFlashAttribute("successMessage", "Announcement posted.");
        return "redirect:/admin/announcements";
    }

    @GetMapping("/admin/announcements/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", AnnouncementForm.from(service.get(id)));
        model.addAttribute("audiences", AnnouncementAudience.values());
        model.addAttribute("editId", id);
        return "admin/announcements/form";
    }

    @PostMapping("/admin/announcements/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") AnnouncementForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("audiences", AnnouncementAudience.values());
            model.addAttribute("editId", id);
            return "admin/announcements/form";
        }
        service.update(id, form);
        redirect.addFlashAttribute("successMessage", "Announcement updated.");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/admin/announcements/{id}/hide")
    public String hide(@PathVariable Long id, RedirectAttributes redirect) {
        service.setActive(id, false);
        redirect.addFlashAttribute("successMessage", "Announcement hidden.");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/admin/announcements/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirect) {
        service.setActive(id, true);
        redirect.addFlashAttribute("successMessage", "Announcement published.");
        return "redirect:/admin/announcements";
    }
}
