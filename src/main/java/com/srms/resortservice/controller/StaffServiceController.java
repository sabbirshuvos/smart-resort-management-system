package com.srms.resortservice.controller;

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
import com.srms.employee.dto.EmployeeView;
import com.srms.employee.service.EmployeeService;
import com.srms.resortservice.dto.ServiceRequestView;
import com.srms.resortservice.entity.ServiceRequestStatus;
import com.srms.resortservice.service.ResortServiceService;
import com.srms.user.entity.RoleName;

/**
 * Service requests for staff. Admin sees all; Manager and Employee only their department
 * (an employee: unassigned requests plus their own). Rules live in {@link ResortServiceService}.
 */
@Controller
public class StaffServiceController {

    private final ResortServiceService services;
    private final EmployeeService employeeService;

    public StaffServiceController(ResortServiceService services, EmployeeService employeeService) {
        this.services = services;
        this.employeeService = employeeService;
    }

    private static String base(AppUserDetails user) {
        return switch (user.getRoleName()) {
            case ADMIN -> "/admin/service-requests";
            case MANAGER -> "/manager/service-requests";
            default -> "/employee/service-requests";
        };
    }

    /** Target of notification links, which don't know the reader's role. */
    @GetMapping("/staff/services/{id}")
    public String redirect(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        if (user.getRoleName() == RoleName.GUEST) {
            return "redirect:/guest/services";
        }
        return "redirect:" + base(user) + "/" + id;
    }

    @GetMapping({"/admin/service-requests", "/manager/service-requests", "/employee/service-requests"})
    public String list(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) ServiceRequestStatus status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<ServiceRequestView> requests = services.search(user.getId(), user.getRoleName(), status, page);
        model.addAttribute("requests", requests);
        model.addAttribute("statuses", ServiceRequestStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("base", base(user));
        model.addAttribute("pageNav", PageNav.of(requests, p -> {
            UriComponentsBuilder b = UriComponentsBuilder.fromPath(base(user)).queryParam("page", p);
            if (status != null) {
                b.queryParam("status", status);
            }
            return b.build().encode().toUriString();
        }));
        return "services/requests";
    }

    @GetMapping({"/admin/service-requests/{id}", "/manager/service-requests/{id}", "/employee/service-requests/{id}"})
    public String details(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        ServiceRequestView request = services.get(user.getId(), user.getRoleName(), id);
        model.addAttribute("request", request);
        model.addAttribute("base", base(user));
        model.addAttribute("canAssign", user.getRoleName() != RoleName.EMPLOYEE);
        if (user.getRoleName() != RoleName.EMPLOYEE) {
            model.addAttribute("staff", employeeService.departmentStaff(request.departmentId()).stream().filter(EmployeeView::enabled).toList());
        }
        return "services/request-detail";
    }

    @PostMapping({"/admin/service-requests/{id}/claim", "/manager/service-requests/{id}/claim", "/employee/service-requests/{id}/claim"})
    public String claim(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        services.claim(user.getId(), user.getRoleName(), id);
        redirect.addFlashAttribute("successMessage", "The request is now yours.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping({"/admin/service-requests/{id}/assign", "/manager/service-requests/{id}/assign"})
    public String assign(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, @RequestParam Long employeeId,
                         RedirectAttributes redirect) {
        services.assign(user.getId(), user.getRoleName(), id, employeeId);
        redirect.addFlashAttribute("successMessage", "Request assigned.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping({"/admin/service-requests/{id}/start", "/manager/service-requests/{id}/start", "/employee/service-requests/{id}/start"})
    public String start(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        services.start(user.getId(), user.getRoleName(), id);
        redirect.addFlashAttribute("successMessage", "Marked as in progress.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping({"/admin/service-requests/{id}/complete", "/manager/service-requests/{id}/complete", "/employee/service-requests/{id}/complete"})
    public String complete(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        services.complete(user.getId(), user.getRoleName(), id);
        redirect.addFlashAttribute("successMessage", "Request completed and any charge added to the guest's invoice.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping({"/admin/service-requests/{id}/cancel", "/manager/service-requests/{id}/cancel"})
    public String cancel(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, RedirectAttributes redirect) {
        services.cancel(user.getId(), user.getRoleName(), id);
        redirect.addFlashAttribute("successMessage", "Request cancelled.");
        return "redirect:" + base(user) + "/" + id;
    }
}
