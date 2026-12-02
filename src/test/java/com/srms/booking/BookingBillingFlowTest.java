package com.srms.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.srms.billing.dto.PaymentForm;
import com.srms.billing.dto.InvoiceView;
import com.srms.billing.entity.InvoiceStatus;
import com.srms.billing.entity.PaymentMethod;
import com.srms.billing.service.InvoiceService;
import com.srms.booking.dto.BookingForm;
import com.srms.booking.entity.BookingStatus;
import com.srms.booking.service.AvailabilityService;
import com.srms.booking.service.BookingService;
import com.srms.common.exception.BusinessRuleException;
import com.srms.room.entity.Room;
import com.srms.room.entity.RoomCategory;
import com.srms.room.repository.RoomCategoryRepository;
import com.srms.room.repository.RoomRepository;
import com.srms.user.entity.Guest;
import com.srms.user.entity.Role;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;
import com.srms.user.repository.GuestRepository;
import com.srms.user.repository.RoleRepository;
import com.srms.user.service.UserService;

/** Booking conflicts, availability, approval, invoice creation and payments against an in-memory database. */
@SpringBootTest(properties = "spring.profiles.active=test")
@ActiveProfiles("test")
@Transactional
class BookingBillingFlowTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:srms_booking_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
    }

    @Autowired private BookingService bookingService;
    @Autowired private AvailabilityService availability;
    @Autowired private InvoiceService invoiceService;
    @Autowired private RoomRepository rooms;
    @Autowired private RoomCategoryRepository categories;
    @Autowired private RoleRepository roles;
    @Autowired private UserService userService;
    @Autowired private GuestRepository guests;

    private Room room;
    private User guestA;
    private User guestB;
    private final LocalDate in = LocalDate.now().plusDays(10);

    @BeforeEach
    void seed() {
        for (RoleName r : RoleName.values()) {
            if (roles.findByName(r.name()).isEmpty()) {
                roles.save(new Role(r));
            }
        }
        RoomCategory cat = categories.save(new RoomCategory("Standard Room", "Standard", 1));
        room = rooms.save(new Room("101", cat, new BigDecimal("100.00"), 2));
        guestA = guest("a@example.com");
        guestB = guest("b@example.com");
    }

    private User guest(String email) {
        User u = userService.createUser("Guest " + email, email, "Secret123", RoleName.GUEST, false);
        guests.save(new Guest(u, "01700000000"));
        return u;
    }

    private BookingForm form(LocalDate from, LocalDate to) {
        BookingForm f = new BookingForm();
        f.setRoomId(room.getId());
        f.setCheckIn(from);
        f.setCheckOut(to);
        f.setGuests(2);
        return f;
    }

    @Test
    void pendingBookingDoesNotBlockTheRoomButConfirmedDoes() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(3)));
        assertThat(availability.isAvailable(room.getId(), in, in.plusDays(3))).isTrue();

        bookingService.approve(id, guestA.getId(), null);
        assertThat(availability.isAvailable(room.getId(), in, in.plusDays(3))).isFalse();
        assertThat(availability.isAvailable(room.getId(), in.plusDays(1), in.plusDays(2))).isFalse();
    }

    @Test
    void backToBackStaysDoNotConflict() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(3)));
        bookingService.approve(id, guestA.getId(), null);
        // checkout day is free for the next guest
        assertThat(availability.isAvailable(room.getId(), in.plusDays(3), in.plusDays(5))).isTrue();
        assertThat(availability.isAvailable(room.getId(), in.minusDays(2), in)).isTrue();
        assertThatThrownByCreate(guestB, in.plusDays(2), in.plusDays(4));
    }

    private void assertThatThrownByCreate(User u, LocalDate from, LocalDate to) {
        assertThatThrownBy(() -> bookingService.create(u.getId(), form(from, to)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void secondOverlappingRequestCannotBeApproved() {
        Long first = bookingService.create(guestA.getId(), form(in, in.plusDays(3)));
        Long second = bookingService.create(guestB.getId(), form(in.plusDays(1), in.plusDays(4)));
        bookingService.approve(first, guestA.getId(), null);
        assertThatThrownBy(() -> bookingService.approve(second, guestA.getId(), null))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(bookingService.get(second).status()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void invalidDatesAreRejected() {
        assertThatThrownByCreate(guestA, in, in);
        assertThatThrownByCreate(guestA, in.plusDays(3), in);
        assertThatThrownByCreate(guestA, LocalDate.now().minusDays(1), in);
    }

    @Test
    void tooManyGuestsIsRejected() {
        BookingForm f = form(in, in.plusDays(2));
        f.setGuests(5);
        assertThatThrownBy(() -> bookingService.create(guestA.getId(), f)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void approvalIssuesInvoiceWithConfiguredTaxAndPaymentsReduceBalance() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(2))); // 2 nights x 100
        bookingService.approve(id, guestA.getId(), null);

        InvoiceView inv = invoiceService.findByBooking(id).orElseThrow();
        // defaults: 5% service, 10% tax -> 200 + 10 = 210, tax 21 => 231
        assertThat(inv.subtotal()).isEqualByComparingTo("200.00");
        assertThat(inv.total()).isEqualByComparingTo("231.00");
        assertThat(inv.status()).isEqualTo(InvoiceStatus.ISSUED);

        PaymentForm pay = new PaymentForm();
        pay.setAmount(new BigDecimal("100.00"));
        pay.setMethod(PaymentMethod.CASH);
        invoiceService.recordPayment(inv.id(), pay, guestA.getId());
        InvoiceView after = invoiceService.get(inv.id());
        assertThat(after.balance()).isEqualByComparingTo("131.00");
        assertThat(after.status()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);

        PaymentForm rest = new PaymentForm();
        rest.setAmount(new BigDecimal("131.00"));
        rest.setMethod(PaymentMethod.CASH);
        invoiceService.recordPayment(inv.id(), rest, guestA.getId());
        assertThat(invoiceService.get(inv.id()).status()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    void overpaymentIsRejected() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(1)));
        bookingService.approve(id, guestA.getId(), null);
        InvoiceView inv = invoiceService.findByBooking(id).orElseThrow();
        PaymentForm pay = new PaymentForm();
        pay.setAmount(inv.total().add(BigDecimal.ONE));
        pay.setMethod(PaymentMethod.CASH);
        assertThatThrownBy(() -> invoiceService.recordPayment(inv.id(), pay, guestA.getId()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cancellingAPaidBookingRefundsAndVoidsTheInvoiceButKeepsHistory() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(1)));
        bookingService.approve(id, guestA.getId(), null);
        InvoiceView inv = invoiceService.findByBooking(id).orElseThrow();
        PaymentForm pay = new PaymentForm();
        pay.setAmount(new BigDecimal("50.00"));
        pay.setMethod(PaymentMethod.CASH);
        invoiceService.recordPayment(inv.id(), pay, guestA.getId());

        bookingService.cancelByGuest(guestA.getId(), id, "Change of plans");

        InvoiceView voided = invoiceService.get(inv.id());
        assertThat(voided.status()).isEqualTo(InvoiceStatus.CANCELLED);
        assertThat(voided.payments()).hasSize(2); // original payment + refund are both kept
        assertThat(availability.isAvailable(room.getId(), in, in.plusDays(1))).isTrue();
    }

    @Test
    void guestCannotCancelSomeoneElsesBooking() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(1)));
        assertThatThrownBy(() -> bookingService.cancelByGuest(guestB.getId(), id, null))
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> bookingService.getForGuest(guestB.getId(), id)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectionNeedsAReason() {
        Long id = bookingService.create(guestA.getId(), form(in, in.plusDays(1)));
        assertThatThrownBy(() -> bookingService.reject(id, guestA.getId(), " ")).isInstanceOf(BusinessRuleException.class);
        bookingService.reject(id, guestA.getId(), "Fully booked for an event");
        assertThat(bookingService.get(id).status()).isEqualTo(BookingStatus.REJECTED);
        assertThat(List.of(invoiceService.findByBooking(id))).allMatch(o -> o.isEmpty());
    }
}
