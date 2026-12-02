package com.srms.report.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.attendance.entity.AttendanceRecord;
import com.srms.attendance.entity.AttendanceStatus;
import com.srms.attendance.entity.LeaveRequest;
import com.srms.attendance.repository.AttendanceRepository;
import com.srms.attendance.repository.LeaveRepository;
import com.srms.billing.entity.Invoice;
import com.srms.billing.entity.InvoiceStatus;
import com.srms.billing.entity.Payment;
import com.srms.billing.entity.PaymentType;
import com.srms.billing.repository.InvoiceRepository;
import com.srms.billing.repository.PaymentRepository;
import com.srms.booking.entity.Booking;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.repository.BookingRepository;
import com.srms.common.web.Csv;
import com.srms.common.web.DateRange;
import com.srms.employee.dto.DepartmentView;
import com.srms.employee.service.DepartmentService;
import com.srms.employee.service.EmployeeService;
import com.srms.feedback.entity.ComplaintCategory;
import com.srms.feedback.entity.ComplaintStatus;
import com.srms.feedback.repository.ComplaintRepository;
import com.srms.feedback.service.FeedbackService;
import com.srms.report.dto.AdminReport;
import com.srms.report.dto.ChartData;
import com.srms.report.dto.ManagerReport;
import com.srms.resortservice.entity.ServiceRequestStatus;
import com.srms.resortservice.repository.ServiceRequestRepository;
import com.srms.resortservice.service.ResortServiceService;
import com.srms.room.service.RoomService;
import com.srms.task.entity.TaskStatus;
import com.srms.task.repository.TaskRepository;
import com.srms.task.service.TaskService;
import com.srms.user.entity.RoleName;

/**
 * Reports and analytics. Every figure is computed from the database; nothing is stored or hard-coded.
 * Admin sees the whole resort. A Manager gets a department-only report.
 */
@Service
public class ReportService {

    public static final int MAX_DAYS = 366;
    private static final Set<BookingStatus> STAYS = EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN, BookingStatus.CHECKED_OUT);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy");

    private final PaymentRepository payments;
    private final InvoiceRepository invoices;
    private final BookingRepository bookings;
    private final AttendanceRepository attendance;
    private final LeaveRepository leaves;
    private final TaskRepository taskRepository;
    private final ComplaintRepository complaints;
    private final ServiceRequestRepository serviceRequests;
    private final RoomService roomService;
    private final TaskService taskService;
    private final ResortServiceService resortServiceService;
    private final FeedbackService feedback;
    private final EmployeeService employeeService;
    private final DepartmentService departmentService;
    private final Clock clock;

    public ReportService(PaymentRepository payments, InvoiceRepository invoices, BookingRepository bookings,
                         AttendanceRepository attendance, LeaveRepository leaves, TaskRepository taskRepository,
                         ComplaintRepository complaints, ServiceRequestRepository serviceRequests, RoomService roomService,
                         TaskService taskService, ResortServiceService resortServiceService, FeedbackService feedback,
                         EmployeeService employeeService, DepartmentService departmentService, Clock clock) {
        this.payments = payments;
        this.invoices = invoices;
        this.bookings = bookings;
        this.attendance = attendance;
        this.leaves = leaves;
        this.taskRepository = taskRepository;
        this.complaints = complaints;
        this.serviceRequests = serviceRequests;
        this.roomService = roomService;
        this.taskService = taskService;
        this.resortServiceService = resortServiceService;
        this.feedback = feedback;
        this.employeeService = employeeService;
        this.departmentService = departmentService;
        this.clock = clock;
    }

    public DateRange range(LocalDate from, LocalDate to) {
        return DateRange.resolve(from, to, DateRange.thisMonth(LocalDate.now(clock)), MAX_DAYS);
    }

    // ------------------------------------------------------------------ admin report

    @Transactional(readOnly = true)
    public AdminReport admin(DateRange range) {
        LocalDateTime start = range.from().atStartOfDay();
        LocalDateTime end = range.to().plusDays(1).atStartOfDay();

        List<Payment> paid = payments.findInRange(start, end);
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;
        Map<YearMonth, BigDecimal> byMonth = new LinkedHashMap<>();
        for (YearMonth m = YearMonth.from(range.from()); !m.isAfter(YearMonth.from(range.to())); m = m.plusMonths(1)) {
            byMonth.put(m, BigDecimal.ZERO);
        }
        for (Payment p : paid) {
            BigDecimal signed = p.getPaymentType() == PaymentType.REFUND ? p.getAmount().negate() : p.getAmount();
            if (p.getPaymentType() == PaymentType.REFUND) {
                refunds = refunds.add(p.getAmount());
            } else {
                revenue = revenue.add(p.getAmount());
            }
            byMonth.merge(YearMonth.from(p.getPaidAt()), signed, BigDecimal::add);
        }
        BigDecimal outstanding = BigDecimal.ZERO;
        long unpaid = 0;
        for (Invoice invoice : invoices.findByStatusNot(InvoiceStatus.CANCELLED)) {
            if (invoice.getBalance().signum() > 0) {
                outstanding = outstanding.add(invoice.getBalance());
                unpaid++;
            }
        }

        long activeRooms = roomService.stats().active();
        List<Booking> stays = bookings.findOverlappingRange(STAYS, range.from(), range.to());
        long nights = 0;
        Map<YearMonth, Long> nightsByMonth = new LinkedHashMap<>();
        Map<YearMonth, Long> availableByMonth = new LinkedHashMap<>();
        for (YearMonth m = YearMonth.from(range.from()); !m.isAfter(YearMonth.from(range.to())); m = m.plusMonths(1)) {
            LocalDate monthStart = m.atDay(1).isBefore(range.from()) ? range.from() : m.atDay(1);
            LocalDate monthEnd = m.atEndOfMonth().isAfter(range.to()) ? range.to() : m.atEndOfMonth();
            long monthNights = 0;
            for (Booking b : stays) {
                monthNights += overlapNights(b, monthStart, monthEnd.plusDays(1));
            }
            nightsByMonth.put(m, monthNights);
            availableByMonth.put(m, activeRooms * (monthEnd.toEpochDay() - monthStart.toEpochDay() + 1));
            nights += monthNights;
        }
        long available = activeRooms * (range.to().toEpochDay() - range.from().toEpochDay() + 1);

        long created = bookings.findCreatedBetween(start, end).size();

        List<String> bookingLabels = new ArrayList<>();
        List<Long> bookingValues = new ArrayList<>();
        for (Object[] row : bookings.countByStatus()) {
            bookingLabels.add(((BookingStatus) row[0]).getLabel());
            bookingValues.add((Long) row[1]);
        }

        List<AdminReport.TopService> top = serviceRequests.completedByItem().stream()
                .limit(5).map(r -> new AdminReport.TopService((String) r[0], (Long) r[1], toMoney(r[2]))).toList();

        long present = 0;
        long late = 0;
        for (AttendanceRecord a : attendance.findInRange(range.from(), range.to(), null)) {
            if (a.getStatus() == AttendanceStatus.LATE) {
                late++;
            } else {
                present++;
            }
        }

        return new AdminReport(range.from(), range.to(), revenue, refunds, outstanding, unpaid, created, nights,
                percent(nights, available), activeRooms,
                chart(byMonth.keySet().stream().map(m -> m.format(MONTH)).toList(), new ArrayList<>(byMonth.values())),
                new ChartData(bookingLabels, bookingValues),
                chart(nightsByMonth.keySet().stream().map(m -> m.format(MONTH)).toList(),
                        nightsByMonth.keySet().stream().map(m -> percent(nightsByMonth.get(m), availableByMonth.get(m))).toList()),
                tasksChart(null), tasksByDepartment(), serviceChart(null),
                ratingChart(), complaintCategoryChart(), top, present, late, approvedLeaveDays(range, null),
                feedback.averageRating(), feedback.publishedCount(), taskService.overdueCount(null));
    }

    // ------------------------------------------------------------------ manager report

    @Transactional(readOnly = true)
    public ManagerReport manager(Long managerUserId, DateRange range) {
        Long departmentId = employeeService.scopeDepartment(managerUserId, RoleName.MANAGER);
        String departmentName = departmentService.list().stream().filter(d -> d.id().equals(departmentId))
                .map(DepartmentView::name).findFirst().orElse("No department assigned");
        long staff = departmentId == null || departmentId < 0 ? 0 : employeeService.activeInDepartment(departmentId).size();

        long present = 0;
        long late = 0;
        Map<LocalDate, Long> perDay = new LinkedHashMap<>();
        for (LocalDate d = range.from(); !d.isAfter(range.to()); d = d.plusDays(1)) {
            perDay.put(d, 0L);
        }
        for (AttendanceRecord a : attendance.findInRange(range.from(), range.to(), departmentId)) {
            if (a.getStatus() == AttendanceStatus.LATE) {
                late++;
            } else {
                present++;
            }
            perDay.merge(a.getWorkDate(), 1L, Long::sum);
        }
        ChartData perDayChart = perDay.size() > 31 ? new ChartData(List.of(), List.of())
                : chart(perDay.keySet().stream().map(d -> d.format(DateTimeFormatter.ofPattern("d MMM"))).toList(), new ArrayList<>(perDay.values()));
        return new ManagerReport(range.from(), range.to(), departmentName, staff, tasksChart(departmentId),
                taskService.overdueCount(departmentId), serviceChart(departmentId), present, late,
                approvedLeaveDays(range, departmentId), perDayChart);
    }

    // ------------------------------------------------------------------ CSV exports

    /** Payments and refunds in the range (Admin). */
    @Transactional(readOnly = true)
    public String revenueCsv(DateRange range) {
        List<List<String>> rows = new ArrayList<>();
        for (Payment p : payments.findInRange(range.from().atStartOfDay(), range.to().plusDays(1).atStartOfDay())) {
            rows.add(List.of(p.getPaidAt().toString(), p.getInvoice().getInvoiceNumber(), p.getPaymentType().name(), p.getMethod().name(),
                    p.getAmount().toPlainString(), p.getReference() == null ? "" : p.getReference()));
        }
        return Csv.of(List.of("Paid at", "Invoice", "Type", "Method", "Amount", "Reference"), rows);
    }

    /** Bookings created in the range (Admin). */
    @Transactional(readOnly = true)
    public String bookingsCsv(DateRange range) {
        List<List<String>> rows = new ArrayList<>();
        for (Booking b : bookings.findCreatedBetween(range.from().atStartOfDay(), range.to().plusDays(1).atStartOfDay())) {
            rows.add(List.of(b.getReference(), b.getGuest().getUser().getFullName(), b.getRoom().getRoomNumber(), b.getCheckIn().toString(),
                    b.getCheckOut().toString(), String.valueOf(b.getNights()), b.getStatus().name(), b.getRoomTotal().toPlainString()));
        }
        return Csv.of(List.of("Reference", "Guest", "Room", "Check-in", "Check-out", "Nights", "Status", "Room total"), rows);
    }

    /** Attendance in the range: Admin all, Manager their department. */
    @Transactional(readOnly = true)
    public String attendanceCsv(Long userId, RoleName role, DateRange range) {
        Long departmentId = employeeService.scopeDepartment(userId, role);
        List<List<String>> rows = new ArrayList<>();
        for (AttendanceRecord a : attendance.findInRange(range.from(), range.to(), departmentId)) {
            rows.add(List.of(a.getWorkDate().toString(), a.getEmployee().getEmployeeCode(), a.getEmployee().getFullName(),
                    a.getCheckInAt() == null ? "" : a.getCheckInAt().toLocalTime().withNano(0).toString(),
                    a.getCheckOutAt() == null ? "" : a.getCheckOutAt().toLocalTime().withNano(0).toString(), a.getStatus().name()));
        }
        return Csv.of(List.of("Date", "Employee ID", "Name", "Check-in", "Check-out", "Status"), rows);
    }

    // ------------------------------------------------------------------ helpers

    private static long overlapNights(Booking b, LocalDate from, LocalDate toExclusive) {
        LocalDate start = b.getCheckIn().isAfter(from) ? b.getCheckIn() : from;
        LocalDate end = b.getCheckOut().isBefore(toExclusive) ? b.getCheckOut() : toExclusive;
        return Math.max(0, end.toEpochDay() - start.toEpochDay());
    }

    private static BigDecimal percent(long part, long whole) {
        if (whole <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(part).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(whole), 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal toMoney(Object value) {
        return value instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(value));
    }

    private static ChartData chart(List<String> labels, List<? extends Number> values) {
        return new ChartData(labels, values);
    }

    private ChartData tasksChart(Long departmentId) {
        Map<TaskStatus, Long> counts = taskService.countsByStatus(departmentId);
        return new ChartData(counts.keySet().stream().map(TaskStatus::getLabel).toList(), new ArrayList<>(counts.values()));
    }

    private ChartData tasksByDepartment() {
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        for (Object[] row : taskRepository.countByDepartment()) {
            labels.add((String) row[0]);
            values.add((Long) row[1]);
        }
        return new ChartData(labels, values);
    }

    private ChartData serviceChart(Long departmentId) {
        Map<ServiceRequestStatus, Long> counts = resortServiceService.countsByStatus(departmentId);
        return new ChartData(counts.keySet().stream().map(ServiceRequestStatus::getLabel).toList(), new ArrayList<>(counts.values()));
    }

    private ChartData ratingChart() {
        Map<Integer, Long> distribution = feedback.ratingDistribution();
        return new ChartData(distribution.keySet().stream().map(i -> i + " star" + (i == 1 ? "" : "s")).toList(), new ArrayList<>(distribution.values()));
    }

    private ChartData complaintCategoryChart() {
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        for (Object[] row : complaints.countByCategory()) {
            labels.add(((ComplaintCategory) row[0]).getLabel());
            values.add((Long) row[1]);
        }
        return new ChartData(labels, values);
    }

    /** Approved leave days that fall inside the range. */
    private long approvedLeaveDays(DateRange range, Long departmentId) {
        long days = 0;
        for (LeaveRequest l : leaves.findApprovedInRange(range.from(), range.to(), departmentId)) {
            LocalDate start = l.getStartDate().isAfter(range.from()) ? l.getStartDate() : range.from();
            LocalDate end = l.getEndDate().isBefore(range.to()) ? l.getEndDate() : range.to();
            days += end.toEpochDay() - start.toEpochDay() + 1;
        }
        return days;
    }

    /** Open complaints for the dashboard. */
    @Transactional(readOnly = true)
    public long openComplaints() {
        Map<ComplaintStatus, Long> counts = feedback.complaintCounts(null);
        return counts.get(ComplaintStatus.OPEN) + counts.get(ComplaintStatus.IN_REVIEW);
    }
}
