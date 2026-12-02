package com.srms.task.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.srms.task.entity.TaskPriority;
import com.srms.task.entity.TaskStatus;

public record TaskView(Long id, String title, String description, TaskPriority priority, TaskStatus status,
                       LocalDate dueDate, boolean overdue, Long assigneeId, String assigneeName, String assigneeCode,
                       Long departmentId, String departmentName, String roomNumber, LocalDateTime createdAt,
                       LocalDateTime completedAt, List<NoteView> notes) {

    public record NoteView(String author, String note, LocalDateTime createdAt) {
    }
}
