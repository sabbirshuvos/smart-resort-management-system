package com.srms.resortservice.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.billing.service.InvoiceService;
import com.srms.booking.entity.Booking;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.repository.BookingRepository;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.employee.entity.Department;
import com.srms.employee.entity.Employee;
import com.srms.employee.repository.DepartmentRepository;
import com.srms.employee.service.EmployeeService;
import com.srms.notification.service.AuditService;
import com.srms.notification.service.NotificationService;
import com.srms.common.sequence.CodeGenerator;
import com.srms.resortservice.dto.ServiceItemForm;
import com.srms.resortservice.dto.ServiceItemView;
import com.srms.resortservice.dto.ServiceRequestForm;
import com.srms.resortservice.dto.ServiceRequestView;
import com.srms.resortservice.entity.ServiceItem;
import com.srms.resortservice.entity.ServiceRequest;
import com.srms.resortservice.entity.ServiceRequestStatus;
import com.srms.resortservice.repository.ServiceItemRepository;
import com.srms.resortservice.repository.ServiceRequestRepository;
import com.srms.user.entity.RoleName;

/**
 * Resort services (catalogue) and guest service requests.
 * Guests can only request services during a stay that is checked in, and only see their own requests.
 * Staff see the requests of their department (Admin: all) and can claim, start and complete them.
 * Completing a request that has a price adds a charge to the guest's invoice.
 */
@Service
public class ResortServiceService {

    public static final int PAGE_SIZE = 15;

    private final ServiceItemRepository items;
    private final ServiceRequestRepository requests;
    private final BookingRepository bookings;
    private final DepartmentRepository departments;
    private final EmployeeService employeeService;
    private final InvoiceService invoiceService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final CodeGenerator codes;
    private final Clock clock;

    public ResortServiceService(ServiceItemRepository items, ServiceRequestRepository requests, BookingRepository bookings,
                                DepartmentRepository departments, EmployeeService employeeService, InvoiceService invoiceService,
                                NotificationService notifications, AuditService audit, CodeGenerator codes, Clock clock) {
        this.items = items;
        this.requests = requests;
        this.bookings = bookings;
        this.departments = departments;
        this.employeeService = employeeService;
        this.invoiceService = invoiceService;
        this.notifications = notifications;
        this.audit = audit;
        this.codes = codes;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ catalogue

    @Transactional(readOnly = true)
    public List<ServiceItemView> activeCatalogue() {
        return items.findByActiveTrueOrderByCategoryAscNameAsc().stream().map(ResortServiceService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceItemView> fullCatalogue() {
        return items.findAllByOrderByCategoryAscNameAsc().stream().map(ResortServiceService::toView).toList();
    }

    @Transactional(readOnly = true)
    public ServiceItemView getItem(Long id) {
        return toView(loadItem(id));
    }

    @Transactional
    public Long createItem(ServiceItemForm form) {
        String name = form.getName().trim();
        if (items.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("A service with this name already exists.");
        }
        ServiceItem item = new ServiceItem(name, form.getCategory(), blankToNull(form.getDescription()), form.getPrice(),
                loadDepartment(form.getDepartmentId()));
        item.setActive(form.isActive());
        items.save(item);
        audit.log("SERVICE_ITEM_CREATED", "ServiceItem", item.getId(), name);
        return item.getId();
    }

    @Transactional
    public void updateItem(Long id, ServiceItemForm form) {
        ServiceItem item = loadItem(id);
        String name = form.getName().trim();
        if (items.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException("A service with this name already exists.");
        }
        item.update(name, form.getCategory(), blankToNull(form.getDescription()), form.getPrice(), loadDepartment(form.getDepartmentId()));
        item.setActive(form.isActive());
        audit.log("SERVICE_ITEM_UPDATED", "ServiceItem", id, name);
    }

    // ------------------------------------------------------------------ guest side

    @Transactional
    public Long request(Long guestUserId, ServiceRequestForm form) {
        Booking booking = bookings.findById(form.getBookingId())
                .filter(b -> b.getGuest().getUser().getId().equals(guestUserId))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BusinessRuleException("Services can be requested while you are checked in.");
        }
        ServiceItem item = loadItem(form.getServiceItemId());
        if (!item.isActive()) {
            throw new BusinessRuleException("This service isn't available right now.");
        }
        ServiceRequest request = requests.save(new ServiceRequest(codes.serviceRequestReference(), booking, item,
                form.getQuantity(), blankToNull(form.getNotes())));
        List<Long> userIds = employeeService.activeInDepartment(item.getDepartment().getId()).stream()
                .map(e -> e.getUser().getId()).toList();
        notifications.notifyUsers(userIds, "New service request " + request.getReference(),
                item.getName() + " x" + request.getQuantity() + ", room " + booking.getRoom().getRoomNumber(), "/staff/services/" + request.getId());
        audit.log("SERVICE_REQUESTED", "ServiceRequest", request.getId(), request.getReference());
        return request.getId();
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestView> listForGuest(Long guestUserId) {
        return requests.findByGuest_User_IdOrderByCreatedAtDescIdDesc(guestUserId).stream().map(ResortServiceService::toView).toList();
    }

    @Transactional
    public void cancelByGuest(Long guestUserId, Long requestId) {
        ServiceRequest request = requests.findById(requestId)
                .filter(r -> r.getGuest().getUser().getId().equals(guestUserId))
                .orElseThrow(() -> new ResourceNotFoundException("Request not found."));
        if (request.getStatus() != ServiceRequestStatus.REQUESTED) {
            throw new BusinessRuleException("This request is already being handled. Please contact the front desk to change it.");
        }
        request.cancel();
        audit.log("SERVICE_REQUEST_CANCELLED", "ServiceRequest", requestId, request.getReference());
    }

    // ------------------------------------------------------------------ staff side

    @Transactional(readOnly = true)
    public Page<ServiceRequestView> search(Long userId, RoleName role, ServiceRequestStatus status, int page) {
        Specification<ServiceRequest> spec = visibleTo(userId, role);
        if (status != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), status));
        }
        return requests.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")))).map(ResortServiceService::toView);
    }

    @Transactional(readOnly = true)
    public ServiceRequestView get(Long userId, RoleName role, Long requestId) {
        return toView(requireVisible(userId, role, requestId));
    }

    /** An employee or manager takes an unassigned request of their department. */
    @Transactional
    public void claim(Long userId, RoleName role, Long requestId) {
        ServiceRequest request = requireVisible(userId, role, requestId);
        if (request.getStatus() != ServiceRequestStatus.REQUESTED) {
            throw new BusinessRuleException("This request has already been taken.");
        }
        Employee me = employeeService.requireByUserId(userId);
        request.assignTo(me);
        audit.log("SERVICE_REQUEST_CLAIMED", "ServiceRequest", requestId, me.getEmployeeCode());
    }

    @Transactional
    public void assign(Long userId, RoleName role, Long requestId, Long employeeId) {
        requireManagerOrAdmin(role);
        ServiceRequest request = requireVisible(userId, role, requestId);
        if (request.getStatus().isFinished()) {
            throw new BusinessRuleException("This request is already closed.");
        }
        Employee employee = employeeService.requireAccessible(userId, role, employeeId);
        if (!request.getDepartment().getId().equals(employee.getDepartmentId())) {
            throw new BusinessRuleException("Choose someone from the " + request.getDepartment().getName() + " department.");
        }
        request.assignTo(employee);
        notifications.notifyUser(employee.getUser().getId(), "Service request assigned: " + request.getReference(),
                request.getServiceItem().getName() + " x" + request.getQuantity(), "/staff/services/" + requestId);
        audit.log("SERVICE_REQUEST_ASSIGNED", "ServiceRequest", requestId, employee.getEmployeeCode());
    }

    @Transactional
    public void start(Long userId, RoleName role, Long requestId) {
        ServiceRequest request = requireHandler(userId, role, requestId);
        if (request.getStatus() != ServiceRequestStatus.ASSIGNED) {
            throw new BusinessRuleException("Only an assigned request can be started.");
        }
        request.start();
        notifications.notifyUser(request.getGuest().getUser().getId(), "Your request is in progress",
                request.getServiceItem().getName() + " (" + request.getReference() + ")", "/guest/services");
    }

    @Transactional
    public void complete(Long userId, RoleName role, Long requestId) {
        ServiceRequest request = requireHandler(userId, role, requestId);
        if (request.getStatus() != ServiceRequestStatus.ASSIGNED && request.getStatus() != ServiceRequestStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Assign the request before completing it.");
        }
        request.complete(LocalDateTime.now(clock));
        BigDecimal unit = request.getUnitPrice();
        if (unit.signum() > 0) {
            invoiceService.addServiceCharge(request.getBooking().getId(), request.getServiceItem().getName() + " (" + request.getReference() + ")",
                    request.getQuantity(), unit);
        }
        notifications.notifyUser(request.getGuest().getUser().getId(), "Your request is complete",
                request.getServiceItem().getName() + " (" + request.getReference() + ")", "/guest/services");
        audit.log("SERVICE_REQUEST_COMPLETED", "ServiceRequest", requestId, request.getReference());
    }

    @Transactional
    public void cancel(Long userId, RoleName role, Long requestId) {
        requireManagerOrAdmin(role);
        ServiceRequest request = requireVisible(userId, role, requestId);
        if (request.getStatus().isFinished()) {
            throw new BusinessRuleException("This request is already closed.");
        }
        request.cancel();
        notifications.notifyUser(request.getGuest().getUser().getId(), "Your request was cancelled",
                request.getServiceItem().getName() + " (" + request.getReference() + ")", "/guest/services");
        audit.log("SERVICE_REQUEST_CANCELLED", "ServiceRequest", requestId, request.getReference());
    }

    @Transactional(readOnly = true)
    public Map<ServiceRequestStatus, Long> countsByStatus(Long scopeDepartmentId) {
        Map<ServiceRequestStatus, Long> result = new EnumMap<>(ServiceRequestStatus.class);
        for (ServiceRequestStatus s : ServiceRequestStatus.values()) {
            result.put(s, 0L);
        }
        for (Object[] row : requests.countByStatus(scopeDepartmentId)) {
            result.put((ServiceRequestStatus) row[0], (Long) row[1]);
        }
        return result;
    }

    // ------------------------------------------------------------------ rules

    /** Admin: everything. Manager and Employee: requests of their own department. */
    private Specification<ServiceRequest> visibleTo(Long userId, RoleName role) {
        if (role == RoleName.ADMIN) {
            return (r, q, cb) -> cb.conjunction();
        }
        Long departmentId = employeeService.departmentIdOfUser(userId);
        if (departmentId == null) {
            return (r, q, cb) -> cb.disjunction();
        }
        Specification<ServiceRequest> inDepartment = (r, q, cb) -> cb.equal(r.get("department").get("id"), departmentId);
        if (role == RoleName.MANAGER) {
            return inDepartment;
        }
        // An employee sees unassigned requests of their department and those assigned to them.
        return inDepartment.and((r, q, cb) -> cb.or(cb.isNull(r.get("assignedTo")),
                cb.equal(r.get("assignedTo").get("user").get("id"), userId)));
    }

    private ServiceRequest requireVisible(Long userId, RoleName role, Long requestId) {
        ServiceRequest request = requests.findById(requestId).orElseThrow(() -> new ResourceNotFoundException("Request not found."));
        if (role == RoleName.ADMIN) {
            return request;
        }
        Long departmentId = employeeService.departmentIdOfUser(userId);
        boolean sameDepartment = departmentId != null && departmentId.equals(request.getDepartment().getId());
        boolean visible = switch (role) {
            case MANAGER -> sameDepartment;
            case EMPLOYEE -> sameDepartment && (request.getAssignedTo() == null || request.getAssignedTo().getUser().getId().equals(userId));
            default -> false;
        };
        if (!visible) {
            throw new ResourceNotFoundException("Request not found.");
        }
        return request;
    }

    /** The assignee, or an Admin / the department's Manager. */
    private ServiceRequest requireHandler(Long userId, RoleName role, Long requestId) {
        ServiceRequest request = requireVisible(userId, role, requestId);
        boolean assignee = request.getAssignedTo() != null && request.getAssignedTo().getUser().getId().equals(userId);
        if (!assignee && role != RoleName.ADMIN && role != RoleName.MANAGER) {
            throw new ResourceNotFoundException("Request not found.");
        }
        return request;
    }

    private static void requireManagerOrAdmin(RoleName role) {
        if (role != RoleName.ADMIN && role != RoleName.MANAGER) {
            throw new ResourceNotFoundException("Request not found.");
        }
    }

    private ServiceItem loadItem(Long id) {
        return items.findById(id).orElseThrow(() -> new ResourceNotFoundException("Service not found."));
    }

    private Department loadDepartment(Long id) {
        return departments.findById(id).orElseThrow(() -> new BusinessRuleException("The chosen department was not found."));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ServiceItemView toView(ServiceItem i) {
        return new ServiceItemView(i.getId(), i.getName(), i.getCategory(), i.getDescription(), i.getPrice(),
                i.getDepartment().getId(), i.getDepartment().getName(), i.isActive());
    }

    private static ServiceRequestView toView(ServiceRequest r) {
        Employee a = r.getAssignedTo();
        return new ServiceRequestView(r.getId(), r.getReference(), r.getGuest().getUser().getFullName(), r.getBooking().getId(),
                r.getBooking().getReference(), r.getBooking().getRoom().getRoomNumber(), r.getServiceItem().getName(),
                r.getDepartment().getName(), r.getDepartment().getId(), r.getQuantity(), r.getUnitPrice(),
                r.getUnitPrice().multiply(BigDecimal.valueOf(r.getQuantity())), r.getNotes(), r.getStatus(),
                a == null ? null : a.getId(), a == null ? null : a.getFullName(), r.getCreatedAt(), r.getCompletedAt());
    }
}
