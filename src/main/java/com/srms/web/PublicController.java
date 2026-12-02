package com.srms.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.srms.room.service.RoomBrowseService;

/** The public home page, built from the rooms the admin has published. */
@Controller
public class PublicController {

    private final RoomBrowseService browseService;

    public PublicController(RoomBrowseService browseService) {
        this.browseService = browseService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("home", browseService.homePage());
        model.addAttribute("today", java.time.LocalDate.now());
        return "public/index";
    }
}
