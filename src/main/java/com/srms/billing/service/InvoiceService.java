package com.srms.billing.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.billing.BillingCalculator;
import com.srms.billing.dto.ChargeForm;
import com.srms.billing.dto.DiscountForm;
import com.srms.billing.dto.InvoiceRow;
import com.srms.billing.dto.InvoiceView;
import com.srms.billing.dto.PaymentForm;
import com.srms.billing.entity.BillingSettings;
import com.srms.billing.entity.Invoice;
import com.srms.billing.entity.InvoiceStatus;
import com.srms.billing.entity.LineType;
import com.srms.billing.entity.PaymentMethod;
import com.srms.billing.entity.PaymentType;
import com.srms.billing.repository.InvoiceRepository;
import com.srms.billing.repository.InvoiceSpecifications;
import com.srms.booking.entity.Booking;
import com.srms.booking.repository.BookingRepository;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.common.sequence.CodeGenerator;
import com.srms.common.web.CurrentUser;
import com.srms.notification.service.AuditService;
import com.srms.notification.service.NotificationService;
import com.srms.user.entity.RoleName;

/**
 * Invoices and payments. Critical operations lock the invoice row and run in one transaction, so two
 * payments recorded at the same moment can never push the balance below zero.
 */
@Service
public class InvoiceService {

    public static final int PAGE_SIZE = 15;
    /** 13 or more digits in a row (optionally split by spaces or dashes) looks like a card number. */
    private static final Pattern CARD_LIKE = Pattern.compile("(?:\\d[ -]?){13,}");

    private final InvoiceRepository invoices;
    private final BookingRepository bookings;
    private final BillingSettingsService settingsService;
    private final CodeGenerator codes;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public InvoiceService(InvoiceRepository invoices, BookingRepository bookings, BillingSettingsService settingsService,
                          CodeGenerator codes, AuditService audit, NotificationService notifications, Clock clock) {
        this.invoices = invoices;
        this.bookings = bookings;
        this.settingsService = settingsService;
        this.codes = codes;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ created from booking events

    /** Issues the invoice for a confirmed booking (does nothing if it already exists). */
    @Transactional
    public void createForBooking(Long bookingId) {
        if (invoices.findByBooking_Id(bookingId).isPresent()) {
            return;
        }
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        BillingSettings settings = settingsService.get();
        Invoice invoice = new Invoice(codes.invoiceNumber(), booking, settings.getServiceChargePercent(),
                settings.getTaxPercent(), LocalDateTime.now(clock));
        invoice.addLine(LineType.ROOM, "Room " + booking.getRoom().getRoomNumber() + " - "
                + booking.getRoom().getCategory().getName() + " (" + booking.getNights() + " night"
                + (booking.getNights() == 1 ? "" : "s") + ")", booking.getNights(), booking.getPricePerNight());
        invoices.save(invoice);
        audit.log("INVOICE_ISSUED", "Invoice", invoice.getId(), invoice.getInvoiceNumber());
    }

    /** Voids the invoice of a cancelled booking. Money already paid is refunded (demo refund record). */
    @Transactional
    public void voidForBooking(Long bookingId) {
        invoices.findByBookingIdForUpdate(bookingId).ifPresent(invoice -> {
            if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
                return;
            }
            if (invoice.getAmountPaid().signum() > 0) {
                invoice.addPayment(PaymentType.REFUND, PaymentMethod.CASH, invoice.getAmountPaid(), null,
                        "Refund because the booking was cancelled", CurrentUser.idOrNull() == null ? systemUser(invoice)
                                : CurrentUser.idOrNull(), LocalDateTime.now(clock));
            }
            invoice.cancel();
            audit.log("INVOICE_VOIDED", "Invoice", invoice.getId(), invoice.getInvoiceNumber());
        });
    }

    /** Adds a charge for a completed resort service to the guest's invoice for that booking. */
    @Transactional
    public void addServiceCharge(Long bookingId, String description, int quantity, BigDecimal unitPrice) {
        if (unitPrice == null || unitPrice.signum() <= 0) {
            return;
        }
        Invoice invoice = invoices.findByBookingIdForUpdate(bookingId)
                .orElseThrow(() -> new BusinessRuleException("There is no invoice for this booking yet."));
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BusinessRuleException("The invoice for this booking was cancelled.");
        }
        invoice.addLine(LineType.SERVICE, description, quantity, unitPrice);
        audit.log("INVOICE_CHARGE_ADDED", "Invoice", invoice.getId(), description);
    }

    // ------------------------------------------------------------------ staff actions

    @Transactional
    public void recordPayment(Long invoiceId, PaymentForm form, Long userId) {
        Invoice invoice = lockOpenInvoice(invoiceId);
        applyPayment(invoice, form, userId, form.getReference());
        audit.log("PAYMENT_RECORDED", "Invoice", invoice.getId(), invoice.getInvoiceNumber() + " " + form.getAmount());
    }

    /** A guest pays their own invoice (demo workflow: no card details are collected). */
    @Transactional
    public void payAsGuest(Long userId, Long invoiceId, PaymentForm form) {
        invoices.findByIdAndGuest_User_Id(invoiceId, userId).orElseThrow(() -> new ResourceNotFoundException("Invoice not found."));
        if (form.getMethod() == PaymentMethod.CASH) {
            throw new BusinessRuleException("Choose one of the online (demo) payment methods, or pay cash at the front desk.");
        }
        Invoice invoice = lockOpenInvoice(invoiceId);
        applyPayment(invoice, form, userId, "DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        audit.log("PAYMENT_RECORDED", "Invoice", invoice.getId(), invoice.getInvoiceNumber() + " demo payment " + form.getAmount());
        notifications.notifyRole(RoleName.ADMIN, "Payment received", invoice.getInvoiceNumber() + ": "
                + form.getAmount() + " paid online (demo).", "/admin/billing/" + invoice.getId());
    }

    @Transactional
    public void applyDiscount(Long invoiceId, DiscountForm form) {
        Invoice invoice = lockOpenInvoice(invoiceId);
        invoice.applyDiscount(form.getAmount(), form.getReason() == null ? null : form.getReason().trim());
        audit.log("INVOICE_DISCOUNT", "Invoice", invoice.getId(), invoice.getInvoiceNumber() + " discount " + form.getAmount());
    }

    @Transactional
    public void addCharge(Long invoiceId, ChargeForm form) {
        Invoice invoice = lockOpenInvoice(invoiceId);
        invoice.addLine(LineType.EXTRA, form.getDescription().trim(), form.getQuantity(), form.getUnitPrice());
        audit.log("INVOICE_CHARGE_ADDED", "Invoice", invoice.getId(), form.getDescription());
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public Page<InvoiceRow> search(InvoiceStatus status, String keyword, int page) {
        Specification<Invoice> spec = InvoiceSpecifications.hasStatus(status).and(InvoiceSpecifications.matches(keyword));
        return invoices.findAll(spec, PageRequest.of(Math.max(page, 0), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "issuedAt").and(Sort.by(Sort.Direction.DESC, "id")))).map(InvoiceService::toRow);
    }

    @Transactional(readOnly = true)
    public InvoiceView get(Long id) {
        return toView(invoices.findById(id).orElseThrow(() -> new ResourceNotFoundException("Invoice not found.")));
    }

    @Transactional(readOnly = true)
    public Optional<InvoiceView> findByBooking(Long bookingId) {
        return invoices.findByBooking_Id(bookingId).map(InvoiceService::toView);
    }

    /** Ownership check included: a guest only ever gets their own invoices. */
    @Transactional(readOnly = true)
    public Page<InvoiceRow> listForGuest(Long userId, int page) {
        return invoices.findByGuest_User_IdOrderByIssuedAtDescIdDesc(userId, PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(InvoiceService::toRow);
    }

    @Transactional(readOnly = true)
    public InvoiceView getForGuest(Long userId, Long invoiceId) {
        return toView(invoices.findByIdAndGuest_User_Id(invoiceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found.")));
    }

    @Transactional(readOnly = true)
    public Optional<InvoiceView> findByBookingForGuest(Long userId, Long bookingId) {
        return invoices.findByBooking_Id(bookingId).filter(i -> i.getGuest().getUser().getId().equals(userId))
                .map(InvoiceService::toView);
    }

    /** Total still owed on the guest's unpaid invoices. */
    @Transactional(readOnly = true)
    public BigDecimal outstandingForGuest(Long userId) {
        return invoices.findByGuest_User_IdAndStatusIn(userId, EnumSet.of(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID))
                .stream().map(Invoice::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Estimate shown on the booking form (uses the current tax and service percentages). */
    @Transactional
    public BillingCalculator.Totals estimate(BigDecimal roomTotal) {
        BillingSettings settings = settingsService.get();
        return BillingCalculator.calculate(roomTotal, BigDecimal.ZERO, settings.getServiceChargePercent(), settings.getTaxPercent());
    }

    // ------------------------------------------------------------------ helpers

    private Invoice lockOpenInvoice(Long invoiceId) {
        Invoice invoice = invoices.findByIdForUpdate(invoiceId).orElseThrow(() -> new ResourceNotFoundException("Invoice not found."));
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BusinessRuleException("This invoice was cancelled and can't be changed.");
        }
        return invoice;
    }

    private void applyPayment(Invoice invoice, PaymentForm form, Long userId, String reference) {
        BigDecimal amount = BillingCalculator.money(form.getAmount());
        if (amount.signum() <= 0) {
            throw new BusinessRuleException("The amount must be more than zero.");
        }
        if (amount.compareTo(invoice.getBalance()) > 0) {
            throw new BusinessRuleException("The amount is more than the balance due.");
        }
        String ref = reference == null || reference.isBlank() ? null : reference.trim();
        String note = form.getNote() == null || form.getNote().isBlank() ? null : form.getNote().trim();
        if ((ref != null && CARD_LIKE.matcher(ref).find()) || (note != null && CARD_LIKE.matcher(note).find())) {
            throw new BusinessRuleException("Please don't enter card numbers. Payment details are never stored here.");
        }
        invoice.addPayment(PaymentType.PAYMENT, form.getMethod(), amount, ref, note, userId, LocalDateTime.now(clock));
        notifications.notifyUser(invoice.getGuest().getUser().getId(), "Payment received",
                "We received " + amount + " for invoice " + invoice.getInvoiceNumber() + ".", "/guest/invoices/" + invoice.getId());
    }

    private static Long systemUser(Invoice invoice) {
        return invoice.getGuest().getUser().getId();
    }

    static InvoiceRow toRow(Invoice i) {
        return new InvoiceRow(i.getId(), i.getInvoiceNumber(), i.getBooking().getId(), i.getBooking().getReference(),
                i.getGuest().getUser().getFullName(), i.getStatus(), i.getTotal(), i.getAmountPaid(), i.getBalance(), i.getIssuedAt());
    }

    static InvoiceView toView(Invoice i) {
        List<InvoiceView.LineView> lines = i.getLines().stream()
                .map(l -> new InvoiceView.LineView(l.getLineType(), l.getDescription(), l.getQuantity(), l.getUnitPrice(), l.getAmount()))
                .toList();
        List<InvoiceView.PaymentView> payments = i.getPayments().stream()
                .map(p -> new InvoiceView.PaymentView(p.getId(), p.getPaymentType(), p.getMethod(), p.getAmount(),
                        p.getReference(), p.getNote(), p.getPaidAt()))
                .toList();
        boolean open = i.getStatus() == InvoiceStatus.ISSUED || i.getStatus() == InvoiceStatus.PARTIALLY_PAID;
        return new InvoiceView(i.getId(), i.getInvoiceNumber(), i.getBooking().getId(), i.getBooking().getReference(),
                i.getGuest().getUser().getFullName(), i.getGuest().getUser().getEmail(), i.getStatus(), lines, payments,
                i.getSubtotal(), i.getDiscountAmount(), i.getDiscountReason(), i.getServicePercent(), i.getServiceCharge(),
                i.getTaxPercent(), i.getTaxAmount(), i.getTotal(), i.getAmountPaid(), i.getBalance(), i.getIssuedAt(), open);
    }
}
