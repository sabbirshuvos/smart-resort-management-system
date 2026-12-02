package com.srms.booking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.booking.dto.BookingFilter;
import com.srms.booking.dto.BookingForm;
import com.srms.booking.dto.BookingView;
import com.srms.booking.entity.Booking;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.event.BookingEvent;
import com.srms.booking.repository.BookingRepository;
import com.srms.booking.repository.BookingSpecifications;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.sequence.CodeGenerator;
import com.srms.config.AppProperties;
import com.srms.notification.service.AuditService;
import com.srms.room.dto.RoomSearchCriteria;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomStatus;
import com.srms.room.repository.RoomRepository;
import com.srms.user.entity.Guest;
import com.srms.user.repository.GuestRepository;

/**
 * Booking rules: creating requests, approval, rejection, cancellation, check-in and check-out.
 * Every change to a booking locks the room row first, so two requests for the same room are processed
 * one after the other and a confirmed booking can never overlap another confirmed or checked-in stay.
 */
@Service
public class BookingService {

    public static final int PAGE_SIZE = 15;
    private static final Long NO_BOOKING = -1L;
    private static final java.util.Set<BookingStatus> OPEN_STATUSES =
            EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);

    private final BookingRepository bookings;
    private final GuestRepository guests;
    private final RoomRepository rooms;
    private final CodeGenerator codes;
    private final ApplicationEventPublisher events;
    private final AuditService audit;
    private final AppProperties properties;
    private final Clock clock;

    public BookingService(BookingRepository bookings, GuestRepository guests, RoomRepository rooms,
                          CodeGenerator codes, ApplicationEventPublisher events, AuditService audit,
                          AppProperties properties, Clock clock) {
        this.bookings = bookings;
        this.guests = guests;
        this.rooms = rooms;
        this.codes = codes;
        this.events = events;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ guest side

    @Transactional
    public Long create(Long userId, BookingForm form) {
        Guest guest = guests.findByUser_Id(userId)
                .orElseThrow(() -> new BusinessRuleException("Only guest accounts can book rooms."));
        validateDates(form.getCheckIn(), form.getCheckOut());

        Room room = rooms.findByIdForUpdate(form.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found."));
        if (room.getStatus() != RoomStatus.ACTIVE) {
            throw new ResourceNotFoundException("Room not found.");
        }
        if (form.getGuests() > room.getMaxGuests()) {
            throw new BusinessRuleException("This room sleeps up to " + room.getMaxGuests() + " guests.");
        }
        if (bookings.existsByGuest_User_IdAndRoom_IdAndCheckInAndCheckOutAndStatusIn(userId, room.getId(),
                form.getCheckIn(), form.getCheckOut(), OPEN_STATUSES)) {
            throw new BusinessRuleException("You already have a booking for this room on these dates.");
        }
        if (bookings.existsOverlap(room.getId(), BookingStatus.BLOCKING, form.getCheckIn(), form.getCheckOut(), NO_BOOKING)) {
            throw new BusinessRuleException("Sorry, this room is no longer available for those dates.");
        }

        int nights = (int) ChronoUnit.DAYS.between(form.getCheckIn(), form.getCheckOut());
        String requests = form.getSpecialRequests() == null || form.getSpecialRequests().isBlank()
                ? null : form.getSpecialRequests().trim();
        Booking booking = bookings.save(new Booking(codes.bookingReference(), guest, room, form.getCheckIn(),
                form.getCheckOut(), form.getGuests(), nights, room.getPricePerNight(), requests));

        publish(BookingEvent.Type.CREATED, booking, null);
        audit.log("BOOKING_CREATED", "Booking", booking.getId(), booking.getReference());
        return booking.getId();
    }

    @Transactional(readOnly = true)
    public Page<BookingView> listForGuest(Long userId, int page) {
        return bookings.findByGuest_User_IdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(this::toView);
    }

    @Transactional(readOnly = true)
    public List<BookingView> recentForGuest(Long userId) {
        return bookings.findTop5ByGuest_User_IdOrderByCreatedAtDescIdDesc(userId).stream().map(this::toView).toList();
    }

    /** @throws ResourceNotFoundException when the booking belongs to someone else (ownership check) */
    @Transactional(readOnly = true)
    public BookingView getForGuest(Long userId, Long bookingId) {
        return toView(bookings.findByIdAndGuest_User_Id(bookingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found.")));
    }

    /** Bookings a guest can attach a service request or a review to. */
    @Transactional(readOnly = true)
    public List<BookingView> forGuestWithStatus(Long userId, java.util.Collection<BookingStatus> statuses) {
        return bookings.findByGuest_User_IdAndStatusIn(userId, statuses).stream().map(this::toView).toList();
    }

    @Transactional
    public void cancelByGuest(Long userId, Long bookingId, String reason) {
        Booking booking = bookings.findByIdAndGuest_User_Id(bookingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (!guestCanCancel(booking)) {
            throw new BusinessRuleException("This booking can no longer be cancelled online. Please contact the resort.");
        }
        cancelInternal(booking, blankToNull(reason, "Cancelled by guest"));
    }

    // ------------------------------------------------------------------ staff side

    @Transactional(readOnly = true)
    public Page<BookingView> search(BookingFilter filter, int page) {
        Specification<Booking> spec = BookingSpecifications.hasStatus(filter.getStatus())
                .and(BookingSpecifications.checkInFrom(filter.getFrom()))
                .and(BookingSpecifications.checkInTo(filter.getTo()))
                .and(BookingSpecifications.matches(filter.getQ()));
        return bookings.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")))).map(this::toView);
    }

    @Transactional(readOnly = true)
    public BookingView get(Long bookingId) {
        return toView(load(bookingId));
    }

    @Transactional
    public void approve(Long bookingId, Long adminUserId, String note) {
        Booking booking = load(bookingId);
        requireStatus(booking, BookingStatus.PENDING, "Only pending bookings can be approved.");
        rooms.findByIdForUpdate(booking.getRoom().getId());
        if (booking.getRoom().getStatus() != RoomStatus.ACTIVE) {
            throw new BusinessRuleException("This room is not active. Reactivate it before approving the booking.");
        }
        if (bookings.existsOverlap(booking.getRoom().getId(), BookingStatus.BLOCKING, booking.getCheckIn(),
                booking.getCheckOut(), booking.getId())) {
            throw new BusinessRuleException("Another confirmed booking overlaps these dates. Reject this request or ask the guest to change dates.");
        }
        booking.confirm(adminUserId, blankToNull(note, null), now());
        publish(BookingEvent.Type.CONFIRMED, booking, null);
        audit.log("BOOKING_APPROVED", "Booking", booking.getId(), booking.getReference());
    }

    @Transactional
    public void reject(Long bookingId, Long adminUserId, String reason) {
        Booking booking = load(bookingId);
        requireStatus(booking, BookingStatus.PENDING, "Only pending bookings can be rejected.");
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Enter a reason so the guest knows why the booking was declined.");
        }
        booking.reject(adminUserId, reason.trim(), now());
        publish(BookingEvent.Type.REJECTED, booking, reason.trim());
        audit.log("BOOKING_REJECTED", "Booking", booking.getId(), booking.getReference());
    }

    @Transactional
    public void cancelByStaff(Long bookingId, String reason) {
        Booking booking = load(bookingId);
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("Only pending or confirmed bookings can be cancelled.");
        }
        cancelInternal(booking, blankToNull(reason, "Cancelled by the resort"));
    }

    @Transactional
    public void checkIn(Long bookingId) {
        Booking booking = load(bookingId);
        requireStatus(booking, BookingStatus.CONFIRMED, "Only confirmed bookings can be checked in.");
        LocalDate today = LocalDate.now(clock);
        if (today.isBefore(booking.getCheckIn()) || !today.isBefore(booking.getCheckOut())) {
            throw new BusinessRuleException("Check-in is only possible between the arrival and departure dates.");
        }
        booking.checkIn(now());
        publish(BookingEvent.Type.CHECKED_IN, booking, null);
        audit.log("BOOKING_CHECKED_IN", "Booking", booking.getId(), booking.getReference());
    }

    @Transactional
    public void checkOut(Long bookingId) {
        Booking booking = load(bookingId);
        requireStatus(booking, BookingStatus.CHECKED_IN, "Only checked-in bookings can be checked out.");
        booking.checkOut(now());
        publish(BookingEvent.Type.CHECKED_OUT, booking, null);
        audit.log("BOOKING_CHECKED_OUT", "Booking", booking.getId(), booking.getReference());
    }

    // ------------------------------------------------------------------ statistics for dashboards

    @Transactional(readOnly = true)
    public Map<BookingStatus, Long> countsByStatus() {
        Map<BookingStatus, Long> result = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            result.put(status, 0L);
        }
        for (Object[] row : bookings.countByStatus()) {
            result.put((BookingStatus) row[0], (Long) row[1]);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<BookingView> arrivalsToday() {
        return bookings.findByStatusAndCheckInOrderByIdAsc(BookingStatus.CONFIRMED, LocalDate.now(clock))
                .stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingView> departuresToday() {
        return bookings.findByStatusAndCheckOutOrderByIdAsc(BookingStatus.CHECKED_IN, LocalDate.now(clock))
                .stream().map(this::toView).toList();
    }

    // ------------------------------------------------------------------ helpers

    private void cancelInternal(Booking booking, String note) {
        booking.cancel(note, now());
        publish(BookingEvent.Type.CANCELLED, booking, note);
        audit.log("BOOKING_CANCELLED", "Booking", booking.getId(), booking.getReference());
    }

    /** Guests may cancel a pending request at any time, and a confirmed booking until the free-cancellation deadline. */
    boolean guestCanCancel(Booking booking) {
        return switch (booking.getStatus()) {
            case PENDING -> true;
            case CONFIRMED -> now().isBefore(cancellationDeadline(booking));
            default -> false;
        };
    }

    LocalDateTime cancellationDeadline(Booking booking) {
        return booking.getCheckIn().atStartOfDay().minusHours(properties.booking().freeCancellationHours());
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        LocalDate today = LocalDate.now(clock);
        if (checkIn.isBefore(today)) {
            throw new BusinessRuleException("Check-in can't be in the past.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessRuleException("Check-out must be after check-in.");
        }
        if (ChronoUnit.DAYS.between(checkIn, checkOut) > RoomSearchCriteria.MAX_NIGHTS) {
            throw new BusinessRuleException("Stays are limited to " + RoomSearchCriteria.MAX_NIGHTS + " nights.");
        }
    }

    private Booking load(Long id) {
        return bookings.findById(id).orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
    }

    private static void requireStatus(Booking booking, BookingStatus expected, String message) {
        if (booking.getStatus() != expected) {
            throw new BusinessRuleException(message);
        }
    }

    private static String blankToNull(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private void publish(BookingEvent.Type type, Booking booking, String note) {
        events.publishEvent(new BookingEvent(type, booking.getId(), booking.getReference(),
                booking.getGuest().getUser().getId(), booking.getRoom().getRoomNumber(),
                booking.getCheckIn(), booking.getCheckOut(), note));
    }

    BookingView toView(Booking b) {
        boolean cancellable = guestCanCancel(b);
        String notice = null;
        if (b.getStatus() == BookingStatus.CONFIRMED) {
            notice = cancellable
                    ? "Free cancellation until " + cancellationDeadline(b).toLocalDate() + " " + cancellationDeadline(b).toLocalTime() + "."
                    : "The free-cancellation period has ended. Please contact the resort to change this booking.";
        }
        return new BookingView(b.getId(), b.getReference(), b.getStatus(), b.getGuest().getId(),
                b.getGuest().getUser().getFullName(), b.getGuest().getUser().getEmail(), b.getGuest().getPhone(),
                b.getRoom().getId(), b.getRoom().getRoomNumber(), b.getRoom().getCategory().getName(),
                b.getCheckIn(), b.getCheckOut(), b.getNights(), b.getGuestCount(), b.getPricePerNight(),
                b.getRoomTotal(), b.getSpecialRequests(), b.getDecisionNote(), b.getCreatedAt(),
                b.getCheckedInAt(), b.getCheckedOutAt(), cancellable, notice);
    }
}
