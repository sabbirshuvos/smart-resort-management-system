package com.srms.feedback.service;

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

import com.srms.booking.dto.BookingView;
import com.srms.booking.entity.Booking;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.repository.BookingRepository;
import com.srms.booking.service.BookingService;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.sequence.CodeGenerator;
import com.srms.employee.entity.Department;
import com.srms.employee.repository.DepartmentRepository;
import com.srms.employee.service.EmployeeService;
import com.srms.feedback.dto.ComplaintForm;
import com.srms.feedback.dto.ComplaintView;
import com.srms.feedback.dto.ContactForm;
import com.srms.feedback.dto.ContactMessageView;
import com.srms.feedback.dto.ReviewForm;
import com.srms.feedback.dto.ReviewView;
import com.srms.feedback.entity.Complaint;
import com.srms.feedback.entity.ComplaintStatus;
import com.srms.feedback.entity.ContactMessage;
import com.srms.feedback.entity.Review;
import com.srms.feedback.entity.ReviewStatus;
import com.srms.feedback.repository.ComplaintRepository;
import com.srms.feedback.repository.ContactMessageRepository;
import com.srms.feedback.repository.ReviewRepository;
import com.srms.notification.service.AuditService;
import com.srms.notification.service.NotificationService;
import com.srms.user.entity.Guest;
import com.srms.user.entity.RoleName;
import com.srms.user.repository.GuestRepository;

/**
 * Guest feedback: reviews (one per completed stay), complaints (guest -> admin -> department) and the public contact form.
 */
@Service
public class FeedbackService {

    public static final int PAGE_SIZE = 10;

    private final ReviewRepository reviews;
    private final ComplaintRepository complaints;
    private final ContactMessageRepository contactMessages;
    private final BookingRepository bookings;
    private final GuestRepository guests;
    private final DepartmentRepository departments;
    private final EmployeeService employeeService;
    private final BookingService bookingService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final CodeGenerator codes;
    private final Clock clock;

    public FeedbackService(ReviewRepository reviews, ComplaintRepository complaints, ContactMessageRepository contactMessages,
                           BookingRepository bookings, GuestRepository guests, DepartmentRepository departments,
                           EmployeeService employeeService, BookingService bookingService, NotificationService notifications,
                           AuditService audit, CodeGenerator codes, Clock clock) {
        this.reviews = reviews;
        this.complaints = complaints;
        this.contactMessages = contactMessages;
        this.bookings = bookings;
        this.guests = guests;
        this.departments = departments;
        this.employeeService = employeeService;
        this.bookingService = bookingService;
        this.notifications = notifications;
        this.audit = audit;
        this.codes = codes;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ reviews

    @Transactional
    public Long submitReview(Long guestUserId, ReviewForm form) {
        Booking booking = ownBooking(guestUserId, form.getBookingId());
        if (booking.getStatus() != BookingStatus.CHECKED_OUT) {
            throw new BusinessRuleException("You can review a stay after you have checked out.");
        }
        if (reviews.existsByBooking_Id(booking.getId())) {
            throw new BusinessRuleException("You have already reviewed this stay.");
        }
        Review review = reviews.save(new Review(booking, form.getRating(), form.getTitle().trim(), form.getComment().trim()));
        notifications.notifyRole(RoleName.ADMIN, "New review: " + review.getRating() + "/5", review.getTitle(), "/admin/reviews");
        audit.log("REVIEW_SUBMITTED", "Review", review.getId(), booking.getReference());
        return review.getId();
    }

    /** Stays this guest has finished and not reviewed yet. */
    @Transactional(readOnly = true)
    public List<BookingView> reviewableStays(Long guestUserId) {
        return bookingService.forGuestWithStatus(guestUserId, List.of(BookingStatus.CHECKED_OUT)).stream()
                .filter(b -> !reviews.existsByBooking_Id(b.id())).toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewView> reviewsOfGuest(Long guestUserId) {
        return reviews.findByGuest_User_IdOrderByCreatedAtDesc(guestUserId).stream().map(FeedbackService::toView).toList();
    }

    @Transactional(readOnly = true)
    public Page<ReviewView> publicReviews(int page) {
        return reviews.findByStatusOrderByCreatedAtDesc(ReviewStatus.PUBLISHED, PageRequest.of(Math.max(page, 0), 9)).map(FeedbackService::toView);
    }

    @Transactional(readOnly = true)
    public List<ReviewView> featuredReviews() {
        return reviews.findTop3ByStatusOrderByRatingDescCreatedAtDesc(ReviewStatus.PUBLISHED).stream().map(FeedbackService::toView).toList();
    }

    @Transactional(readOnly = true)
    public Page<ReviewView> allReviews(int page) {
        return reviews.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), PAGE_SIZE)).map(FeedbackService::toView);
    }

    /** Average rating of published reviews, or null when there are none. */
    @Transactional(readOnly = true)
    public Double averageRating() {
        return reviews.averagePublishedRating();
    }

    @Transactional(readOnly = true)
    public long publishedCount() {
        return reviews.countPublished();
    }

    @Transactional(readOnly = true)
    public Map<Integer, Long> ratingDistribution() {
        Map<Integer, Long> result = new java.util.LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) {
            result.put(i, 0L);
        }
        for (Object[] row : reviews.ratingDistribution()) {
            result.put((Integer) row[0], (Long) row[1]);
        }
        return result;
    }

    @Transactional
    public void setReviewStatus(Long reviewId, ReviewStatus status) {
        Review review = reviews.findById(reviewId).orElseThrow(() -> new ResourceNotFoundException("Review not found."));
        review.setStatus(status);
        audit.log("REVIEW_" + status.name(), "Review", reviewId, null);
    }

    @Transactional
    public void replyToReview(Long reviewId, String reply) {
        Review review = reviews.findById(reviewId).orElseThrow(() -> new ResourceNotFoundException("Review not found."));
        String text = reply == null ? "" : reply.trim();
        if (text.length() > 500) {
            throw new BusinessRuleException("The reply can be up to 500 characters.");
        }
        review.setAdminReply(text.isEmpty() ? null : text);
        audit.log("REVIEW_REPLIED", "Review", reviewId, null);
    }

    // ------------------------------------------------------------------ complaints: guest

    @Transactional
    public Long submitComplaint(Long guestUserId, ComplaintForm form) {
        Guest guest = guests.findByUser_Id(guestUserId).orElseThrow(() -> new ResourceNotFoundException("Guest not found."));
        Booking booking = form.getBookingId() == null ? null : ownBooking(guestUserId, form.getBookingId());
        Complaint complaint = complaints.save(new Complaint(codes.complaintReference(), guest, booking, form.getCategory(),
                form.getSubject().trim(), form.getDescription().trim()));
        notifications.notifyRole(RoleName.ADMIN, "New complaint " + complaint.getReference(), complaint.getSubject(), "/admin/complaints/" + complaint.getId());
        audit.log("COMPLAINT_SUBMITTED", "Complaint", complaint.getId(), complaint.getReference());
        return complaint.getId();
    }

    @Transactional(readOnly = true)
    public List<ComplaintView> complaintsOfGuest(Long guestUserId) {
        return complaints.findByGuest_User_IdOrderByCreatedAtDescIdDesc(guestUserId).stream().map(FeedbackService::toView).toList();
    }

    @Transactional(readOnly = true)
    public ComplaintView complaintOfGuest(Long guestUserId, Long complaintId) {
        return complaints.findById(complaintId).filter(c -> c.getGuest().getUser().getId().equals(guestUserId))
                .map(FeedbackService::toView).orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
    }

    // ------------------------------------------------------------------ complaints: staff

    @Transactional(readOnly = true)
    public Page<ComplaintView> searchComplaints(Long userId, RoleName role, ComplaintStatus status, int page) {
        Specification<Complaint> spec = complaintsVisibleTo(userId, role);
        if (status != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), status));
        }
        return complaints.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")))).map(FeedbackService::toView);
    }

    @Transactional(readOnly = true)
    public ComplaintView getComplaint(Long userId, RoleName role, Long complaintId) {
        return toView(requireComplaint(userId, role, complaintId));
    }

    @Transactional
    public void assignComplaint(Long complaintId, Long departmentId) {
        Complaint complaint = complaints.findById(complaintId).orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        if (complaint.getStatus().isFinished()) {
            throw new BusinessRuleException("This complaint is already closed.");
        }
        Department department = departments.findById(departmentId).orElseThrow(() -> new BusinessRuleException("Department not found."));
        complaint.assignDepartment(department);
        List<Long> managerUsers = employeeService.activeInDepartment(departmentId).stream()
                .filter(e -> e.isManager()).map(e -> e.getUser().getId()).toList();
        notifications.notifyUsers(managerUsers, "Complaint assigned: " + complaint.getReference(), complaint.getSubject(),
                "/manager/complaints/" + complaintId);
        audit.log("COMPLAINT_ASSIGNED", "Complaint", complaintId, department.getName());
    }

    @Transactional
    public void resolveComplaint(Long userId, RoleName role, Long complaintId, String response) {
        Complaint complaint = requireComplaint(userId, role, complaintId);
        if (complaint.getStatus().isFinished()) {
            throw new BusinessRuleException("This complaint is already closed.");
        }
        if (response == null || response.isBlank()) {
            throw new BusinessRuleException("Write a response for the guest.");
        }
        if (response.length() > 1000) {
            throw new BusinessRuleException("The response can be up to 1000 characters.");
        }
        complaint.resolve(userId, response.trim(), LocalDateTime.now(clock));
        notifications.notifyUser(complaint.getGuest().getUser().getId(), "Your complaint " + complaint.getReference() + " was answered",
                complaint.getSubject(), "/guest/complaints/" + complaintId);
        audit.log("COMPLAINT_RESOLVED", "Complaint", complaintId, complaint.getReference());
    }

    @Transactional
    public void closeComplaint(Long complaintId, Long adminUserId) {
        Complaint complaint = complaints.findById(complaintId).orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        if (complaint.getStatus() == ComplaintStatus.CLOSED) {
            return;
        }
        complaint.close(adminUserId, LocalDateTime.now(clock));
        audit.log("COMPLAINT_CLOSED", "Complaint", complaintId, complaint.getReference());
    }

    @Transactional(readOnly = true)
    public Map<ComplaintStatus, Long> complaintCounts(Long scopeDepartmentId) {
        Map<ComplaintStatus, Long> result = new EnumMap<>(ComplaintStatus.class);
        for (ComplaintStatus s : ComplaintStatus.values()) {
            result.put(s, 0L);
        }
        for (Object[] row : complaints.countByStatus(scopeDepartmentId)) {
            result.put((ComplaintStatus) row[0], (Long) row[1]);
        }
        return result;
    }

    // ------------------------------------------------------------------ contact messages

    @Transactional
    public void submitContact(ContactForm form) {
        if (form.getWebsite() != null && !form.getWebsite().isBlank()) {
            return; // honeypot filled in by a bot: pretend it worked
        }
        ContactMessage message = contactMessages.save(new ContactMessage(form.getName().trim(), form.getEmail().trim(),
                form.getSubject().trim(), form.getMessage().trim()));
        notifications.notifyRole(RoleName.ADMIN, "New contact message", message.getSubject(), "/admin/messages");
    }

    @Transactional(readOnly = true)
    public Page<ContactMessageView> messages(int page) {
        return contactMessages.findAllByOrderByHandledAscCreatedAtDesc(PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(m -> new ContactMessageView(m.getId(), m.getName(), m.getEmail(), m.getSubject(), m.getMessage(), m.isHandled(), m.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public long unhandledMessages() {
        return contactMessages.countByHandledFalse();
    }

    @Transactional
    public void setMessageHandled(Long id, boolean handled) {
        ContactMessage message = contactMessages.findById(id).orElseThrow(() -> new ResourceNotFoundException("Message not found."));
        message.setHandled(handled);
    }

    // ------------------------------------------------------------------ rules and mapping

    private Booking ownBooking(Long guestUserId, Long bookingId) {
        return bookings.findById(bookingId).filter(b -> b.getGuest().getUser().getId().equals(guestUserId))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
    }

    /** Admin: all complaints. Manager: those assigned to their department. Others: none. */
    private Specification<Complaint> complaintsVisibleTo(Long userId, RoleName role) {
        if (role == RoleName.ADMIN) {
            return (r, q, cb) -> cb.conjunction();
        }
        Long departmentId = role == RoleName.MANAGER ? employeeService.departmentIdOfUser(userId) : null;
        if (departmentId == null) {
            return (r, q, cb) -> cb.disjunction();
        }
        return (r, q, cb) -> cb.equal(r.get("department").get("id"), departmentId);
    }

    private Complaint requireComplaint(Long userId, RoleName role, Long complaintId) {
        Complaint complaint = complaints.findById(complaintId).orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        if (role == RoleName.ADMIN) {
            return complaint;
        }
        Long departmentId = role == RoleName.MANAGER ? employeeService.departmentIdOfUser(userId) : null;
        if (departmentId == null || complaint.getDepartment() == null || !complaint.getDepartment().getId().equals(departmentId)) {
            throw new ResourceNotFoundException("Complaint not found.");
        }
        return complaint;
    }

    private static ReviewView toView(Review r) {
        return new ReviewView(r.getId(), displayName(r.getGuest().getUser().getFullName()), r.getRating(), r.getTitle(), r.getComment(),
                r.getStatus(), r.getAdminReply(), r.getBooking().getRoom().getCategory().getName(), r.getCreatedAt());
    }

    /** Public pages show first name and last initial only. */
    static String displayName(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length < 2) {
            return parts[0];
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }

    private static ComplaintView toView(Complaint c) {
        Booking b = c.getBooking();
        Department d = c.getDepartment();
        return new ComplaintView(c.getId(), c.getReference(), c.getGuest().getUser().getFullName(), b == null ? null : b.getId(),
                b == null ? null : b.getReference(), c.getCategory(), c.getSubject(), c.getDescription(), c.getStatus(),
                d == null ? null : d.getId(), d == null ? null : d.getName(), c.getResponse(), c.getCreatedAt(), c.getResolvedAt());
    }
}
