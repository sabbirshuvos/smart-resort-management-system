package com.srms.employee.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.common.exception.BusinessRuleException;
import com.srms.employee.dto.DepartmentForm;
import com.srms.employee.service.DepartmentService;
import com.srms.employee.service.EmployeeService;

import jakarta.validation.Valid;

/** Admin: departments and department managers. */
@Controller
public class AdminDepartmentController {

    private final DepartmentService departmentService;
    private final EmployeeService employeeService;

    public AdminDepartmentController(DepartmentService departmentService, EmployeeService employeeService) {
        this.departmentService = departmentService;
        this.employeeService = employeeService;
    }

    @GetMapping("/admin/departments")
    public String list(Model model) {
        model.addAttribute("departments", departmentService.list());
        return "admin/departments/list";
    }

    @GetMapping("/admin/departments/new")
    public String newForm(Model model) {
        model.addAttribute("form", new DepartmentForm());
        model.addAttribute("editId", null);
        model.addAttribute("managers", employeeService.activeManagers());
        return "admin/departments/form";
    }

    @PostMapping("/admin/departments")
    public String create(@Valid @ModelAttribute("form") DepartmentForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                departmentService.create(form);
                redirect.addFlashAttribute("successMessage", "Department created.");
                return "redirect:/admin/departments";
            } catch (BusinessRuleException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        model.addAttribute("managers", employeeService.activeManagers());
        return "admin/departments/form";
    }

    @GetMapping("/admin/departments/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", DepartmentForm.from(departmentService.get(id)));
        model.addAttribute("editId", id);
        model.addAttribute("managers", employeeService.activeManagers());
        return "admin/departments/form";
    }

    @PostMapping("/admin/departments/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DepartmentForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                departmentService.update(id, form);
                redirect.addFlashAttribute("successMessage", "Department updated.");
                return "redirect:/admin/departments";
            } catch (BusinessRuleException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        model.addAttribute("editId", id);
        model.addAttribute("managers", employeeService.activeManagers());
        return "admin/departments/form";
    }
}
