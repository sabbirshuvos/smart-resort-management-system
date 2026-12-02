package com.srms.web;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.srms.common.system.SystemStatusService;

/**
 * Developer-only page that shows system status and the UI component kit.
 * Only registered with the "dev" profile, so it does not exist in production.
 */
@Controller
@Profile("dev")
@RequestMapping("/dev")
public class DevController {

    private final SystemStatusService systemStatusService;

    public DevController(SystemStatusService systemStatusService) {
        this.systemStatusService = systemStatusService;
    }

    @GetMapping("/foundation")
    public String foundation(Model model) {
        model.addAttribute("status", systemStatusService.current());
        return "dev/foundation";
    }
}
