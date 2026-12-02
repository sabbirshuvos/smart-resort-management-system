package com.srms.room.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.web.PageNav;
import com.srms.room.dto.AdminRoomFilter;
import com.srms.room.dto.AdminRoomRow;
import com.srms.room.dto.RoomDetailView;
import com.srms.room.dto.RoomForm;
import com.srms.room.entity.RoomStatus;
import com.srms.room.service.DuplicateRoomNumberException;
import com.srms.room.service.RoomService;

import jakarta.validation.Valid;

/** Admin room management. Access is limited to ADMIN by the /admin/** rule in SecurityConfig. */
@Controller
@RequestMapping("/admin/rooms")
public class AdminRoomController {

    private final RoomService roomService;

    public AdminRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    /** Trims text fields and turns empty text into null, so " 205 " is accepted as "205". */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String list(@ModelAttribute("filter") AdminRoomFilter filter,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<AdminRoomRow> rooms = roomService.search(filter, page);
        model.addAttribute("rooms", rooms);
        model.addAttribute("pageNav", PageNav.of(rooms, p -> listUrl(filter, p)));
        model.addAttribute("categories", roomService.categories());
        model.addAttribute("statuses", RoomStatus.values());
        model.addAttribute("stats", roomService.stats());
        return "admin/rooms/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("roomForm", new RoomForm());
        populateForm(model, null);
        return "admin/rooms/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("roomForm") RoomForm form, BindingResult bindingResult,
                         @RequestParam(name = "images", required = false) List<MultipartFile> images,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                Long id = roomService.create(form, images);
                redirectAttributes.addFlashAttribute("successMessage", "Room " + form.getRoomNumber().trim().toUpperCase(java.util.Locale.ROOT) + " was added.");
                return "redirect:/admin/rooms/" + id;
            } catch (DuplicateRoomNumberException ex) {
                bindingResult.rejectValue("roomNumber", "room.duplicate", ex.getMessage());
            } catch (BusinessRuleException ex) {
                bindingResult.reject("room.error", ex.getMessage());
            }
        }
        populateForm(model, null);
        return "admin/rooms/form";
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("room", roomService.getDetail(id));
        return "admin/rooms/view";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("roomForm", roomService.getForm(id));
        populateForm(model, id);
        return "admin/rooms/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("roomForm") RoomForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = "images", required = false) List<MultipartFile> images,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                roomService.update(id, form, images);
                redirectAttributes.addFlashAttribute("successMessage", "Room details were saved.");
                return "redirect:/admin/rooms/" + id;
            } catch (DuplicateRoomNumberException ex) {
                bindingResult.rejectValue("roomNumber", "room.duplicate", ex.getMessage());
            } catch (BusinessRuleException ex) {
                bindingResult.reject("room.error", ex.getMessage());
            }
        }
        populateForm(model, id);
        return "admin/rooms/form";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        roomService.changeStatus(id, RoomStatus.INACTIVE);
        redirectAttributes.addFlashAttribute("successMessage",
                "The room was deactivated. It is hidden from the website and can't be booked.");
        return "redirect:/admin/rooms/" + id;
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        roomService.changeStatus(id, RoomStatus.ACTIVE);
        redirectAttributes.addFlashAttribute("successMessage", "The room is active again.");
        return "redirect:/admin/rooms/" + id;
    }

    @PostMapping("/{id}/images/{imageId}/delete")
    public String deleteImage(@PathVariable Long id, @PathVariable Long imageId, RedirectAttributes redirectAttributes) {
        roomService.removeImage(id, imageId);
        redirectAttributes.addFlashAttribute("successMessage", "The image was removed.");
        return "redirect:/admin/rooms/" + id + "/edit";
    }

    @PostMapping("/{id}/images/{imageId}/primary")
    public String makePrimary(@PathVariable Long id, @PathVariable Long imageId, RedirectAttributes redirectAttributes) {
        roomService.makePrimary(id, imageId);
        redirectAttributes.addFlashAttribute("successMessage", "The main image was updated.");
        return "redirect:/admin/rooms/" + id + "/edit";
    }

    private void populateForm(Model model, Long roomId) {
        model.addAttribute("categories", roomService.categories());
        model.addAttribute("facilities", roomService.facilities());
        model.addAttribute("statuses", RoomStatus.values());
        model.addAttribute("roomId", roomId);
        if (roomId != null) {
            RoomDetailView room = roomService.getDetail(roomId);
            model.addAttribute("images", room.images());
        }
    }

    private static String listUrl(AdminRoomFilter filter, int page) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/admin/rooms");
        if (StringUtils.hasText(filter.getQ())) {
            builder.queryParam("q", filter.getQ().trim());
        }
        if (filter.getCategoryId() != null) {
            builder.queryParam("categoryId", filter.getCategoryId());
        }
        if (filter.getStatus() != null) {
            builder.queryParam("status", filter.getStatus());
        }
        if (StringUtils.hasText(filter.getSort())) {
            builder.queryParam("sort", filter.getSort());
        }
        if (page > 0) {
            builder.queryParam("page", page);
        }
        return builder.build().encode().toUriString();
    }
}
