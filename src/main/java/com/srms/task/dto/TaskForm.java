package com.srms.task.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.srms.task.entity.TaskPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TaskForm {

    @NotNull(message = "Choose who the task is for.")
    private Long employeeId;

    @NotBlank(message = "Enter a task title.")
    @Size(max = 150, message = "Keep the title under 150 characters.")
    private String title;

    @Size(max = 1000, message = "Keep the description under 1,000 characters.")
    private String description;

    @NotNull(message = "Choose a priority.")
    private TaskPriority priority = TaskPriority.MEDIUM;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dueDate;

    private Long roomId;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }
}
