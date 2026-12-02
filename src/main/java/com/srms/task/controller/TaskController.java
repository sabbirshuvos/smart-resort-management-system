package com.srms.task.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

import com.srms.auth.security.AppUserDetails;
import com.srms.common.web.PageNav;
import com.srms.employee.dto.EmployeeView;
import com.srms.employee.service.EmployeeService;
import com.srms.task.dto.TaskForm;
import com.srms.task.dto.TaskView;
import com.srms.task.entity.TaskPriority;
import com.srms.task.entity.TaskStatus;
import com.srms.task.service.TaskService;
import com.srms.user.entity.RoleName;

import jakarta.validation.Valid;

/**
 * Tasks for all three staff-facing roles. Admin ({@code /admin/tasks}) and Manager ({@code /manager/tasks}) assign and
 * track; Employee ({@code /employee/tasks}) sees and updates only their own. Visibility is enforced in TaskService.
 */
@Controller
public class TaskController {

    private final TaskService taskService;
    private final EmployeeService employeeService;

    public TaskController(TaskService taskService, EmployeeService employeeService) {
        this.taskService = taskService;
        this.employeeService = employeeService;
    }

    private static String base(AppUserDetails user) {
        return switch (user.getRoleName()) {
            case ADMIN -> "/admin/tasks";
            case MANAGER -> "/manager/tasks";
            default -> "/employee/tasks";
        };
    }

    private static boolean canManage(AppUserDetails user) {
        return user.getRoleName() == RoleName.ADMIN || user.getRoleName() == RoleName.MANAGER;
    }

    @GetMapping({"/admin/tasks", "/manager/tasks", "/employee/tasks"})
    public String list(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) TaskStatus status,
                       @RequestParam(required = false) TaskPriority priority, @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<TaskView> tasks = taskService.search(user.getId(), user.getRoleName(), status, priority, q, page);
        model.addAttribute("tasks", tasks);
        model.addAttribute("statuses", TaskStatus.values());
        model.addAttribute("priorities", TaskPriority.values());
        model.addAttribute("status", status);
        model.addAttribute("priority", priority);
        model.addAttribute("q", q);
        model.addAttribute("base", base(user));
        model.addAttribute("canManage", canManage(user));
        model.addAttribute("pageNav", PageNav.of(tasks, p -> {
            UriComponentsBuilder b = UriComponentsBuilder.fromPath(base(user)).queryParam("page", p);
            if (status != null) {
                b.queryParam("status", status);
            }
            if (priority != null) {
                b.queryParam("priority", priority);
            }
            if (q != null && !q.isBlank()) {
                b.queryParam("q", q);
            }
            return b.build().encode().toUriString();
        }));
        return "tasks/list";
    }

    @GetMapping({"/admin/tasks/new", "/manager/tasks/new"})
    public String newTask(@AuthenticationPrincipal AppUserDetails user, @RequestParam(required = false) Long employeeId, Model model) {
        TaskForm form = new TaskForm();
        form.setEmployeeId(employeeId);
        model.addAttribute("form", form);
        formData(user, model);
        return "tasks/form";
    }

    @PostMapping({"/admin/tasks", "/manager/tasks"})
    public String create(@AuthenticationPrincipal AppUserDetails user, @Valid @ModelAttribute("form") TaskForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            formData(user, model);
            return "tasks/form";
        }
        Long id = taskService.create(user.getId(), user.getRoleName(), form);
        redirect.addFlashAttribute("successMessage", "Task assigned.");
        return "redirect:" + base(user) + "/" + id;
    }

    @GetMapping({"/admin/tasks/{id}", "/manager/tasks/{id}", "/employee/tasks/{id}"})
    public String details(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        model.addAttribute("task", taskService.get(user.getId(), user.getRoleName(), id));
        model.addAttribute("base", base(user));
        model.addAttribute("canManage", canManage(user));
        model.addAttribute("statuses", TaskStatus.values());
        if (canManage(user)) {
            model.addAttribute("employees", assignable(user));
        }
        return "tasks/detail";
    }

    @PostMapping({"/admin/tasks/{id}/status", "/manager/tasks/{id}/status", "/employee/tasks/{id}/status"})
    public String status(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, @RequestParam TaskStatus status,
                         @RequestParam(required = false) String note, RedirectAttributes redirect) {
        taskService.updateStatus(user.getId(), user.getRoleName(), id, status, note);
        redirect.addFlashAttribute("successMessage", "Task updated.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping({"/admin/tasks/{id}/notes", "/manager/tasks/{id}/notes", "/employee/tasks/{id}/notes"})
    public String note(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, @RequestParam String note,
                       RedirectAttributes redirect) {
        taskService.addNote(user.getId(), user.getRoleName(), id, note);
        redirect.addFlashAttribute("successMessage", "Note added.");
        return "redirect:" + base(user) + "/" + id;
    }

    @PostMapping({"/admin/tasks/{id}/reassign", "/manager/tasks/{id}/reassign"})
    public String reassign(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, @RequestParam Long employeeId,
                           RedirectAttributes redirect) {
        taskService.reassign(user.getId(), user.getRoleName(), id, employeeId);
        redirect.addFlashAttribute("successMessage", "Task reassigned.");
        return "redirect:" + base(user) + "/" + id;
    }

    private void formData(AppUserDetails user, Model model) {
        model.addAttribute("employees", assignable(user));
        model.addAttribute("rooms", taskService.roomOptions());
        model.addAttribute("priorities", TaskPriority.values());
        model.addAttribute("base", base(user));
    }

    private java.util.List<EmployeeView> assignable(AppUserDetails user) {
        if (user.getRoleName() == RoleName.ADMIN) {
            return employeeService.activeStaff();
        }
        Long scope = employeeService.scopeDepartment(user.getId(), user.getRoleName());
        return scope == null || scope.equals(EmployeeService.NO_DEPARTMENT) ? java.util.List.of()
                : employeeService.departmentStaff(scope).stream().filter(EmployeeView::enabled).toList();
    }
}
