
package com.srms.web;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.srms.attendance.service.AttendanceService;
import com.srms.attendance.service.LeaveService;
import com.srms.attendance.service.ShiftService;
import com.srms.auth.security.AppUserDetails;
import com.srms.billing.service.InvoiceService;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.service.BookingService;
import com.srms.common.web.DateRange;
import com.srms.employee.service.EmployeeService;
import com.srms.feedback.service.FeedbackService;
import com.srms.notification.service.AnnouncementService;
import com.srms.report.service.ReportService;
import com.srms.resortservice.entity.ServiceRequestStatus;
import com.srms.resortservice.service.ResortServiceService;
import com.srms.room.service.RoomService;
import com.srms.task.entity.TaskStatus;
import com.srms.task.service.TaskService;
import com.srms.user.entity.RoleName;

@Controller
public class DashboardController {

    private final RoomService roomService;
    private final BookingService bookingService;
    private final InvoiceService invoiceService;
    private final EmployeeService employeeService;
    private final TaskService taskService;
    private final ResortServiceService resortServiceService;
    private final FeedbackService feedback;
    private final ReportService reportService;
    private final ShiftService shiftService;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final AnnouncementService announcements;
    private final Clock clock;

    public DashboardController(RoomService roomService, BookingService bookingService, InvoiceService invoiceService,
                               EmployeeService employeeService, TaskService taskService, ResortServiceService resortServiceService,
                               FeedbackService feedback, ReportService reportService, ShiftService shiftService,
                               AttendanceService attendanceService, LeaveService leaveService, AnnouncementService announcements,
                               Clock clock) {
        this.roomService = roomService;
        this.bookingService = bookingService;
        this.invoiceService = invoiceService;
        this.employeeService = employeeService;
        this.taskService = taskService;
        this.resortServiceService = resortServiceService;
        this.feedback = feedback;
        this.reportService = reportService;
        this.shiftService = shiftService;
        this.attendanceService = attendanceService;
        this.leaveService = leaveService;
        this.announcements = announcements;
        this.clock = clock;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AppUserDetails user) {
        if (user == null) {
            return "redirect:/login";
        }
        return "redirect:" + user.getRoleName().getDashboardPath();
    }

    @GetMapping("/admin/dashboard")
    public String admin(Model model) {
        LocalDate today = LocalDate.now(clock);
        DateRange month = DateRange.thisMonth(today);

        var report = reportService.admin(month);
        Map<BookingStatus, Long> bookingCounts = bookingService.countsByStatus();
        var taskCounts = taskService.countsByStatus(null);
        var serviceCounts = resortServiceService.countsByStatus(null);

        model.addAttribute("roomStats", roomService.stats());
        model.addAttribute("bookingCounts", bookingCounts);
        model.addAttribute("pendingBookings",
                bookingCounts.getOrDefault(BookingStatus.PENDING, 0L));
        model.addAttribute("checkedInBookings",
                bookingCounts.getOrDefault(BookingStatus.CHECKED_IN, 0L));
        model.addAttribute("arrivals", bookingService.arrivalsToday());
        model.addAttribute("departures", bookingService.departuresToday());
        model.addAttribute("report", report);
        model.addAttribute("taskCounts", taskCounts);
        model.addAttribute("openTasks",
                taskCounts.getOrDefault(TaskStatus.PENDING, 0L)
                + taskCounts.getOrDefault(TaskStatus.IN_PROGRESS, 0L));
        model.addAttribute("serviceCounts", serviceCounts);
        model.addAttribute("openServiceRequests",
                serviceCounts.getOrDefault(ServiceRequestStatus.REQUESTED, 0L)
                + serviceCounts.getOrDefault(ServiceRequestStatus.ASSIGNED, 0L)
                + serviceCounts.getOrDefault(ServiceRequestStatus.IN_PROGRESS, 0L));
        model.addAttribute("openComplaints", reportService.openComplaints());
        model.addAttribute("unhandledMessages", feedback.unhandledMessages());
        model.addAttribute("staffCount", employeeService.activeCount());
        model.addAttribute("pendingLeave", leaveService.pendingCount());
        model.addAttribute("announcements", announcements.currentFor(RoleName.ADMIN));

        return "admin/dashboard";
    }

    @GetMapping("/manager/dashboard")
    public String manager(@AuthenticationPrincipal AppUserDetails user, Model model) {
        Long departmentId = employeeService.scopeDepartment(user.getId(), RoleName.MANAGER);
        LocalDate today = LocalDate.now(clock);
        boolean hasDepartment = departmentId != null && departmentId >= 0;

        var taskCounts = taskService.countsByStatus(departmentId);
        var serviceCounts = resortServiceService.countsByStatus(departmentId);

        long openTasks =
                taskCounts.getOrDefault(TaskStatus.PENDING, 0L)
                + taskCounts.getOrDefault(TaskStatus.IN_PROGRESS, 0L);

        long newServiceRequests =
                serviceCounts.getOrDefault(ServiceRequestStatus.REQUESTED, 0L);

        model.addAttribute("hasDepartment", hasDepartment);
        model.addAttribute("staffCount",
                hasDepartment ? employeeService.activeInDepartment(departmentId).size() : 0);
        model.addAttribute("taskCounts", taskCounts);
        model.addAttribute("openTasks", openTasks);
        model.addAttribute("overdueTasks", taskService.overdueCount(departmentId));
        model.addAttribute("serviceCounts", serviceCounts);
        model.addAttribute("newServiceRequests", newServiceRequests);
        model.addAttribute("pendingLeave",
                leaveService.search(departmentId,
                        com.srms.attendance.entity.LeaveStatus.PENDING, 0).getTotalElements());
        model.addAttribute("todaysShifts", shiftService.list(today, today, departmentId));
        model.addAttribute("todaysAttendance", attendanceService.list(today, today, departmentId));
        model.addAttribute("myTasks", taskService.openForUser(user.getId()));
        model.addAttribute("announcements", announcements.currentFor(RoleName.MANAGER));

        return "manager/dashboard";
    }

    @GetMapping("/employee/dashboard")
    public String employee(@AuthenticationPrincipal AppUserDetails user, Model model) {
        LocalDate today = LocalDate.now(clock);

        model.addAttribute("profile", employeeService.profileOf(user.getId()));
        model.addAttribute("myTasks", taskService.openForUser(user.getId()));
        model.addAttribute("todayShifts",
                shiftService.forEmployeeUser(user.getId(), today, today));
        model.addAttribute("upcomingShifts",
                shiftService.forEmployeeUser(user.getId(), today.plusDays(1), today.plusDays(7)));
        model.addAttribute("attendanceToday",
                attendanceService.today(user.getId()).orElse(null));
        model.addAttribute("openRequests",
                resortServiceService.search(user.getId(), RoleName.EMPLOYEE,
                        ServiceRequestStatus.REQUESTED, 0).getTotalElements());
        model.addAttribute("announcements", announcements.currentFor(RoleName.EMPLOYEE));

        return "employee/dashboard";
    }

    @GetMapping("/guest/dashboard")
    public String guest(@AuthenticationPrincipal AppUserDetails user, Model model) {
        List<com.srms.booking.dto.BookingView> recent =
                bookingService.recentForGuest(user.getId());
        BigDecimal outstanding = invoiceService.outstandingForGuest(user.getId());

        model.addAttribute("recentBookings", recent);
        model.addAttribute("activeStays",
                bookingService.forGuestWithStatus(user.getId(),
                        List.of(BookingStatus.CHECKED_IN)));
        model.addAttribute("upcoming",
                bookingService.forGuestWithStatus(user.getId(),
                        List.of(BookingStatus.CONFIRMED, BookingStatus.PENDING)));
        model.addAttribute("outstanding", outstanding);
        model.addAttribute("reviewable", feedback.reviewableStays(user.getId()).size());
        model.addAttribute("announcements", announcements.currentFor(RoleName.GUEST));

        return "guest/dashboard";
    }
}
