package com.srms.task.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.employee.entity.Employee;
import com.srms.employee.service.EmployeeService;
import com.srms.notification.service.AuditService;
import com.srms.notification.service.NotificationService;
import com.srms.room.entity.Room;
import com.srms.room.repository.RoomRepository;
import com.srms.task.dto.TaskForm;
import com.srms.task.dto.TaskView;
import com.srms.task.entity.Task;
import com.srms.task.entity.TaskNote;
import com.srms.task.entity.TaskPriority;
import com.srms.task.entity.TaskStatus;
import com.srms.task.repository.TaskNoteRepository;
import com.srms.task.repository.TaskRepository;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;
import com.srms.user.repository.UserRepository;

/**
 * Task assignment and tracking.
 * Who sees what: Admin every task, Manager the tasks of their department, Employee only tasks assigned to them.
 * Anything outside that is answered as "not found".
 */
@Service
public class TaskService {

    public static final int PAGE_SIZE = 15;
    private static final Set<TaskStatus> OPEN = EnumSet.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS);

    public record RoomOption(Long id, String roomNumber) {
    }

    private final TaskRepository tasks;
    private final TaskNoteRepository notes;
    private final EmployeeService employeeService;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    public TaskService(TaskRepository tasks, TaskNoteRepository notes, EmployeeService employeeService, RoomRepository rooms,
                       UserRepository users, NotificationService notifications, AuditService audit, Clock clock) {
        this.tasks = tasks;
        this.notes = notes;
        this.employeeService = employeeService;
        this.rooms = rooms;
        this.users = users;
        this.notifications = notifications;
        this.audit = audit;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ create and manage (Admin / Manager)

    @Transactional
    public Long create(Long actorUserId, RoleName actorRole, TaskForm form) {
        Employee assignee = employeeService.requireAccessible(actorUserId, actorRole, form.getEmployeeId());
        if (!assignee.getUser().isEnabled()) {
            throw new BusinessRuleException("This employee's account is disabled.");
        }
        if (form.getDueDate() != null && form.getDueDate().isBefore(LocalDate.now(clock))) {
            throw new BusinessRuleException("The due date can't be in the past.");
        }
        Room room = form.getRoomId() == null ? null : rooms.findById(form.getRoomId())
                .orElseThrow(() -> new BusinessRuleException("The chosen room was not found."));
        String description = form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim();
        Task task = tasks.save(new Task(form.getTitle().trim(), description, form.getPriority(), form.getDueDate(),
                assignee, room, actorUserId));
        notifications.notifyUser(assignee.getUser().getId(), "New task: " + task.getTitle(),
                "Priority " + task.getPriority() + (task.getDueDate() == null ? "" : ", due " + task.getDueDate()), taskLink(assignee, task.getId()));
        audit.log("TASK_CREATED", "Task", task.getId(), task.getTitle() + " -> " + assignee.getEmployeeCode());
        return task.getId();
    }

    @Transactional
    public void reassign(Long actorUserId, RoleName actorRole, Long taskId, Long newEmployeeId) {
        requireStaff(actorRole);
        Task task = requireAccessible(actorUserId, actorRole, taskId);
        if (task.getStatus().isFinished()) {
            throw new BusinessRuleException("Finished tasks can't be reassigned.");
        }
        Employee assignee = employeeService.requireAccessible(actorUserId, actorRole, newEmployeeId);
        task.assignTo(assignee);
        notifications.notifyUser(assignee.getUser().getId(), "Task assigned to you: " + task.getTitle(), "Please check the details.",
                taskLink(assignee, taskId));
        audit.log("TASK_REASSIGNED", "Task", taskId, "-> " + assignee.getEmployeeCode());
    }

    // ------------------------------------------------------------------ progress (assignee or staff in scope)

    @Transactional
    public void updateStatus(Long actorUserId, RoleName actorRole, Long taskId, TaskStatus newStatus, String note) {
        Task task = requireAccessible(actorUserId, actorRole, taskId);
        boolean staff = actorRole == RoleName.ADMIN || actorRole == RoleName.MANAGER;
        if (task.getStatus().isFinished()) {
            throw new BusinessRuleException("This task is already " + task.getStatus().getLabel().toLowerCase(Locale.ROOT) + ".");
        }
        if (newStatus == task.getStatus()) {
            return;
        }
        if (!staff && newStatus != TaskStatus.IN_PROGRESS && newStatus != TaskStatus.COMPLETED) {
            throw new BusinessRuleException("You can mark a task as in progress or completed.");
        }
        if (newStatus == TaskStatus.PENDING) {
            throw new BusinessRuleException("A task can't go back to pending.");
        }
        task.changeStatus(newStatus, LocalDateTime.now(clock));
        if (note != null && !note.isBlank()) {
            notes.save(new TaskNote(task, actorUserId, truncate(note.trim())));
        }
        boolean byAssignee = task.getAssignedTo().getUser().getId().equals(actorUserId);
        if (newStatus == TaskStatus.COMPLETED || newStatus == TaskStatus.IN_PROGRESS) {
            if (byAssignee && !task.getCreatedByUserId().equals(actorUserId)) {
                notifications.notifyUser(task.getCreatedByUserId(),
                        "Task " + (newStatus == TaskStatus.COMPLETED ? "completed" : "started") + ": " + task.getTitle(),
                        task.getAssignedTo().getFullName() + " updated the task.",
                        (actorRole == RoleName.MANAGER ? "/manager/tasks/" : "/admin/tasks/") + task.getId());
            }
        } else if (newStatus == TaskStatus.CANCELLED && !byAssignee) {
            notifications.notifyUser(task.getAssignedTo().getUser().getId(), "Task cancelled: " + task.getTitle(), "No further work is needed.",
                    taskLink(task.getAssignedTo(), task.getId()));
        }
        audit.log("TASK_" + newStatus.name(), "Task", taskId, task.getTitle());
    }

    @Transactional
    public void addNote(Long actorUserId, RoleName actorRole, Long taskId, String note) {
        Task task = requireAccessible(actorUserId, actorRole, taskId);
        if (note == null || note.isBlank()) {
            throw new BusinessRuleException("Write a note first.");
        }
        notes.save(new TaskNote(task, actorUserId, truncate(note.trim())));
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public TaskView get(Long actorUserId, RoleName actorRole, Long taskId) {
        return toView(requireAccessible(actorUserId, actorRole, taskId));
    }

    @Transactional(readOnly = true)
    public Page<TaskView> search(Long actorUserId, RoleName actorRole, TaskStatus status, TaskPriority priority,
                                 String keyword, int page) {
        Specification<Task> spec = visibleTo(actorUserId, actorRole);
        if (status != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), status));
        }
        if (priority != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("priority"), priority));
        }
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            spec = spec.and((r, q, cb) -> cb.or(cb.like(cb.lower(r.get("title")), pattern, '\\'),
                    cb.like(cb.lower(r.get("assignedTo").get("user").get("fullName")), pattern, '\\')));
        }
        return tasks.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")))).map(t -> toView(t, List.of()));
    }

    /** The signed-in person's unfinished tasks, soonest due first. */
    @Transactional(readOnly = true)
    public List<TaskView> openForUser(Long userId) {
        return tasks.findByAssignedTo_User_IdAndStatusInOrderByDueDateAscIdAsc(userId, OPEN).stream()
                .map(t -> toView(t, List.of())).toList();
    }

    @Transactional(readOnly = true)
    public Map<TaskStatus, Long> countsByStatus(Long scopeDepartmentId) {
        Map<TaskStatus, Long> result = new EnumMap<>(TaskStatus.class);
        for (TaskStatus s : TaskStatus.values()) {
            result.put(s, 0L);
        }
        for (Object[] row : tasks.countByStatus(scopeDepartmentId)) {
            result.put((TaskStatus) row[0], (Long) row[1]);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public long overdueCount(Long scopeDepartmentId) {
        return tasks.countOverdue(OPEN, LocalDate.now(clock), scopeDepartmentId);
    }

    @Transactional(readOnly = true)
    public List<RoomOption> roomOptions() {
        return rooms.findAll(Sort.by("roomNumber")).stream().map(r -> new RoomOption(r.getId(), r.getRoomNumber())).toList();
    }

    // ------------------------------------------------------------------ access rules

    private Specification<Task> visibleTo(Long userId, RoleName role) {
        return switch (role) {
            case ADMIN -> (r, q, cb) -> cb.conjunction();
            case MANAGER -> {
                Long departmentId = employeeService.scopeDepartment(userId, role);
                yield (r, q, cb) -> cb.or(cb.equal(r.get("department").get("id"), departmentId),
                        cb.equal(r.get("assignedTo").get("user").get("id"), userId));
            }
            default -> (r, q, cb) -> cb.equal(r.get("assignedTo").get("user").get("id"), userId);
        };
    }

    private Task requireAccessible(Long userId, RoleName role, Long taskId) {
        Task task = tasks.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Task not found."));
        boolean assignee = task.getAssignedTo().getUser().getId().equals(userId);
        boolean allowed = switch (role) {
            case ADMIN -> true;
            case MANAGER -> assignee || (task.getDepartment() != null
                    && task.getDepartment().getId().equals(employeeService.departmentIdOfUser(userId)));
            case EMPLOYEE -> assignee;
            default -> false;
        };
        if (!allowed) {
            throw new ResourceNotFoundException("Task not found.");
        }
        return task;
    }

    private static void requireStaff(RoleName role) {
        if (role != RoleName.ADMIN && role != RoleName.MANAGER) {
            throw new ResourceNotFoundException("Task not found.");
        }
    }

    private static String taskLink(Employee assignee, Long taskId) {
        return (assignee.isManager() ? "/manager/tasks/" : "/employee/tasks/") + taskId;
    }

    private static String truncate(String text) {
        return text.length() > 500 ? text.substring(0, 500) : text;
    }

    // ------------------------------------------------------------------ mapping

    private TaskView toView(Task task) {
        return toView(task, notes.findByTask_IdOrderByCreatedAtAscIdAsc(task.getId()));
    }

    private TaskView toView(Task t, List<TaskNote> noteEntities) {
        Map<Long, String> names = noteEntities.isEmpty() ? Map.of()
                : users.findAllById(noteEntities.stream().map(TaskNote::getAuthorUserId).distinct().toList())
                        .stream().collect(Collectors.toMap(User::getId, User::getFullName));
        List<TaskView.NoteView> noteViews = noteEntities.stream()
                .map(n -> new TaskView.NoteView(names.getOrDefault(n.getAuthorUserId(), "Unknown"), n.getNote(), n.getCreatedAt())).toList();
        boolean overdue = t.getDueDate() != null && !t.getStatus().isFinished() && t.getDueDate().isBefore(LocalDate.now(clock));
        Employee e = t.getAssignedTo();
        return new TaskView(t.getId(), t.getTitle(), t.getDescription(), t.getPriority(), t.getStatus(), t.getDueDate(), overdue,
                e.getId(), e.getFullName(), e.getEmployeeCode(), t.getDepartment() == null ? null : t.getDepartment().getId(),
                t.getDepartment() == null ? null : t.getDepartment().getName(), t.getRoom() == null ? null : t.getRoom().getRoomNumber(),
                t.getCreatedAt(), t.getCompletedAt(), noteViews);
    }
}
