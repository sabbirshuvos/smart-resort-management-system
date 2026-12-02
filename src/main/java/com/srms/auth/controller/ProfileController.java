package com.srms.auth.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.auth.security.AppUserDetails;
import com.srms.common.exception.BusinessRuleException;
import com.srms.employee.service.EmployeeService;
import com.srms.user.entity.RoleName;
import com.srms.user.service.GuestProfileService;

/** "My profile" for guests (contact details) and staff (contact and emergency details). Admins have no profile page. */
@Controller
public class ProfileController {

    private final EmployeeService employeeService;
    private final GuestProfileService guestProfileService;

    public ProfileController(EmployeeService employeeService, GuestProfileService guestProfileService) {
        this.employeeService = employeeService;
        this.guestProfileService = guestProfileService;
    }

    @GetMapping("/account/profile")
    public String profile(@AuthenticationPrincipal AppUserDetails user, Model model) {
        RoleName role = user.getRoleName();
        if (role == RoleName.GUEST) {
            model.addAttribute("guestProfile", guestProfileService.get(user.getId()));
        } else if (role == RoleName.ADMIN) {
            throw new com.srms.common.exception.ResourceNotFoundException("Administrators do not have a staff profile.");
        } else {
            model.addAttribute("employee", employeeService.profileOf(user.getId()));
        }
        return "account/profile";
    }

    @PostMapping("/account/profile")
    public String save(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) String phone,
                       @RequestParam(required = false) String address, @RequestParam(required = false) String nationality,
                       @RequestParam(required = false) String emergencyContact, RedirectAttributes redirect) {
        if (phone != null && phone.length() > 30 || address != null && address.length() > 255
                || nationality != null && nationality.length() > 60 || emergencyContact != null && emergencyContact.length() > 120) {
            throw new BusinessRuleException("One of the fields is too long.");
        }
        if (user.getRoleName() == RoleName.GUEST) {
            if (phone == null || phone.isBlank()) {
                throw new BusinessRuleException("A phone number is required.");
            }
            guestProfileService.update(user.getId(), phone, address, nationality);
        } else if (user.getRoleName() == RoleName.ADMIN) {
            throw new com.srms.common.exception.ResourceNotFoundException("Administrators do not have a staff profile.");
        } else {
            employeeService.updateOwnContact(user.getId(), phone, emergencyContact);
        }
        redirect.addFlashAttribute("successMessage", "Profile saved.");
        return "redirect:/account/profile";
    }
}
