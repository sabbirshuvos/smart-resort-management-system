package com.srms.resortservice.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.common.exception.BusinessRuleException;
import com.srms.employee.service.DepartmentService;
import com.srms.resortservice.dto.ServiceItemForm;
import com.srms.resortservice.dto.ServiceItemView;
import com.srms.resortservice.entity.ServiceCategory;
import com.srms.resortservice.service.ResortServiceService;

import jakarta.validation.Valid;

/** Admin management of the resort service catalogue. */
@Controller
public class AdminServiceCatalogController {

    private final ResortServiceService services;
    private final DepartmentService departmentService;

    public AdminServiceCatalogController(ResortServiceService services, DepartmentService departmentService) {
        this.services = services;
        this.departmentService = departmentService;
    }

    @GetMapping("/admin/services")
    public String list(Model model) {
        model.addAttribute("items", services.fullCatalogue());
        return "admin/services/list";
    }

    @GetMapping("/admin/services/new")
    public String newItem(Model model) {
        model.addAttribute("form", new ServiceItemForm());
        formData(model, null);
        return "admin/services/form";
    }

    @PostMapping("/admin/services")
    public String create(@Valid @ModelAttribute("form") ServiceItemForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            formData(model, null);
            return "admin/services/form";
        }
        try {
            services.createItem(form);
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            formData(model, null);
            return "admin/services/form";
        }
        redirect.addFlashAttribute("successMessage", "Service added.");
        return "redirect:/admin/services";
    }

    @GetMapping("/admin/services/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        ServiceItemView item = services.getItem(id);
        ServiceItemForm form = new ServiceItemForm();
        form.setName(item.name());
        form.setCategory(item.category());
        form.setDescription(item.description());
        form.setPrice(item.price());
        form.setDepartmentId(item.departmentId());
        form.setActive(item.active());
        model.addAttribute("form", form);
        formData(model, id);
        return "admin/services/form";
    }

    @PostMapping("/admin/services/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ServiceItemForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            formData(model, id);
            return "admin/services/form";
        }
        try {
            services.updateItem(id, form);
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            formData(model, id);
            return "admin/services/form";
        }
        redirect.addFlashAttribute("successMessage", "Service updated.");
        return "redirect:/admin/services";
    }

    private void formData(Model model, Long id) {
        model.addAttribute("itemId", id);
        model.addAttribute("categories", ServiceCategory.values());
        model.addAttribute("departments", departmentService.listActive());
    }
}
