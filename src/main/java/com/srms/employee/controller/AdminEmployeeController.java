package com.srms.employee.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.web.PageNav;
import com.srms.employee.dto.EmployeeForm;
import com.srms.employee.dto.EmployeeView;
import com.srms.employee.service.DepartmentService;
import com.srms.employee.service.EmployeeService;
import com.srms.user.entity.RoleName;

import jakarta.validation.Valid;

/** Admin: staff accounts, employee IDs, profiles, enable/disable and password reset. */
@Controller
public class AdminEmployeeController {

    private final EmployeeService employeeService;
    private final DepartmentService departmentService;

    public AdminEmployeeController(EmployeeService employeeService, DepartmentService departmentService) {
        this.employeeService = employeeService;
        this.departmentService = departmentService;
    }

    @GetMapping("/admin/employees")
    public String list(@RequestParam(required = false) String q, @RequestParam(required = false) Long departmentId,
                       @RequestParam(required = false) Boolean enabled, @RequestParam(defaultValue = "0") int page, Model model) {
        Page<EmployeeView> employees = employeeService.search(q, departmentId, enabled, null, page);
        model.addAttribute("employees", employees);
        model.addAttribute("departments", departmentService.list());
        model.addAttribute("q", q);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("enabled", enabled);
        model.addAttribute("pageNav", PageNav.of(employees, p -> {
            UriComponentsBuilder b = UriComponentsBuilder.fromPath("/admin/employees").queryParam("page", p);
            if (q != null && !q.isBlank()) {
                b.queryParam("q", q);
            }
            if (departmentId != null) {
                b.queryParam("departmentId", departmentId);
            }
            if (enabled != null) {
                b.queryParam("enabled", enabled);
            }
            return b.build().encode().toUriString();
        }));
        return "admin/employees/list";
    }

    @GetMapping("/admin/employees/new")
    public String newForm(Model model) {
        model.addAttribute("form", new EmployeeForm());
        formData(model, null);
        return "admin/employees/form";
    }

    @PostMapping("/admin/employees")
    public String create(@Valid @ModelAttribute("form") EmployeeForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                Long id = employeeService.create(form);
                redirect.addFlashAttribute("successMessage", "Staff account created. They must change the temporary password at first sign-in.");
                return "redirect:/admin/employees/" + id;
            } catch (BusinessRuleException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        formData(model, null);
        return "admin/employees/form";
    }

    @GetMapping("/admin/employees/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("employee", employeeService.get(id));
        return "admin/employees/view";
    }

    @GetMapping("/admin/employees/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        EmployeeView view = employeeService.get(id);
        model.addAttribute("form", EmployeeForm.from(view));
        formData(model, view);
        return "admin/employees/form";
    }

    @PostMapping("/admin/employees/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") EmployeeForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                employeeService.update(id, form);
                redirect.addFlashAttribute("successMessage", "Profile updated.");
                return "redirect:/admin/employees/" + id;
            } catch (BusinessRuleException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        formData(model, employeeService.get(id));
        return "admin/employees/form";
    }

    @PostMapping("/admin/employees/{id}/disable")
    public String disable(@PathVariable Long id, RedirectAttributes redirect) {
        employeeService.setEnabled(id, false);
        redirect.addFlashAttribute("successMessage", "Account disabled. The person can no longer sign in.");
        return "redirect:/admin/employees/" + id;
    }

    @PostMapping("/admin/employees/{id}/enable")
    public String enable(@PathVariable Long id, RedirectAttributes redirect) {
        employeeService.setEnabled(id, true);
        redirect.addFlashAttribute("successMessage", "Account enabled.");
        return "redirect:/admin/employees/" + id;
    }

    @PostMapping("/admin/employees/{id}/reset-password")
    public String resetPassword(@PathVariable Long id, @RequestParam String temporaryPassword, RedirectAttributes redirect) {
        employeeService.resetPassword(id, temporaryPassword);
        redirect.addFlashAttribute("successMessage", "Temporary password set. Share it securely; it must be changed at next sign-in.");
        return "redirect:/admin/employees/" + id;
    }

    private void formData(Model model, EmployeeView existing) {
        model.addAttribute("departments", departmentService.listActive());
        model.addAttribute("roles", new RoleName[] {RoleName.EMPLOYEE, RoleName.MANAGER});
        model.addAttribute("existing", existing);
    }
}
