package com.srms.employee.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.srms.auth.security.AppUserDetails;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.web.PageNav;
import com.srms.employee.dto.EmployeeView;
import com.srms.employee.service.EmployeeService;

/** Manager: read-only view of the people in their own department. */
@Controller
public class ManagerEmployeeController {

    private final EmployeeService employeeService;

    public ManagerEmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/manager/employees")
    public String list(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Long departmentId = employeeService.departmentIdOfUser(user.getId());
        Page<EmployeeView> employees = departmentId == null
                ? Page.empty() : employeeService.search(q, null, null, departmentId, page);
        model.addAttribute("employees", employees);
        model.addAttribute("hasDepartment", departmentId != null);
        model.addAttribute("q", q);
        model.addAttribute("pageNav", PageNav.of(employees, p -> "/manager/employees?page=" + p));
        return "manager/employees/list";
    }

    @GetMapping("/manager/employees/{id}")
    public String details(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        // requireManaged answers "not found" for people outside the manager's department
        employeeService.requireManaged(user.getId(), id);
        EmployeeView view = employeeService.get(id);
        if (view == null) {
            throw new ResourceNotFoundException("Employee not found.");
        }
        model.addAttribute("employee", view);
        return "manager/employees/view";
    }
}
