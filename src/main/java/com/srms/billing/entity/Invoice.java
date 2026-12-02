package com.srms.billing.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.billing.BillingCalculator;
import com.srms.booking.entity.Booking;
import com.srms.common.entity.BaseEntity;
import com.srms.common.exception.BusinessRuleException;
import com.srms.user.entity.Guest;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * The bill for one booking. Tax and service percentages are copied from the settings when the invoice
 * is issued, so later changes to the settings never alter old invoices. All amounts are BigDecimal.
 */
@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {

    @Column(name = "invoice_number", nullable = false, unique = true, length = 30)
    private String invoiceNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @jakarta.persistence.ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private Guest guest;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "discount_reason", length = 200)
    private String discountReason;

    @Column(name = "service_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal servicePercent;

    @Column(name = "service_charge", nullable = false, precision = 10, scale = 2)
    private BigDecimal serviceCharge = BigDecimal.ZERO;

    @Column(name = "tax_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxPercent;

    @Column(name = "tax_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "amount_paid", nullable = false, precision = 10, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<InvoiceLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("paidAt ASC, id ASC")
    private List<Payment> payments = new ArrayList<>();

    protected Invoice() {
        // required by JPA
    }

    public Invoice(String invoiceNumber, Booking booking, BigDecimal servicePercent, BigDecimal taxPercent, LocalDateTime issuedAt) {
        this.invoiceNumber = invoiceNumber;
        this.booking = booking;
        this.guest = booking.getGuest();
        this.servicePercent = servicePercent;
        this.taxPercent = taxPercent;
        this.issuedAt = issuedAt;
    }

    public InvoiceLine addLine(LineType type, String description, int quantity, BigDecimal unitPrice) {
        InvoiceLine line = new InvoiceLine(this, type, description, quantity, unitPrice);
        lines.add(line);
        recalculate();
        return line;
    }

    /** Sets the discount (never more than the subtotal) and recalculates. */
    public void applyDiscount(BigDecimal amount, String reason) {
        BigDecimal discount = BillingCalculator.money(amount);
        if (discount.signum() < 0) {
            throw new BusinessRuleException("The discount can't be negative.");
        }
        if (discount.compareTo(subtotal) > 0) {
            throw new BusinessRuleException("The discount can't be more than the subtotal.");
        }
        this.discountAmount = discount;
        this.discountReason = discount.signum() == 0 ? null : reason;
        recalculate();
        if (amountPaid.compareTo(total) > 0) {
            throw new BusinessRuleException("This discount would leave the invoice overpaid. Record a refund first.");
        }
    }

    public Payment addPayment(PaymentType type, PaymentMethod method, BigDecimal amount, String reference,
                              String note, Long userId, LocalDateTime now) {
        Payment payment = new Payment(this, type, method, amount, reference, note, userId, now);
        payments.add(payment);
        amountPaid = type == PaymentType.PAYMENT ? amountPaid.add(amount) : amountPaid.subtract(amount);
        refreshStatus();
        return payment;
    }

    /** Voids the invoice. Anything already paid must have been refunded by the caller first. */
    public void cancel() {
        this.status = InvoiceStatus.CANCELLED;
    }

    public void recalculate() {
        BigDecimal sum = lines.stream().map(InvoiceLine::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BillingCalculator.Totals totals = BillingCalculator.calculate(sum, discountAmount, servicePercent, taxPercent);
        this.subtotal = totals.subtotal();
        this.discountAmount = totals.discount();
        this.serviceCharge = totals.serviceCharge();
        this.taxAmount = totals.tax();
        this.total = totals.total();
        refreshStatus();
    }

    void refreshStatus() {
        if (status == InvoiceStatus.CANCELLED) {
            return;
        }
        if (amountPaid.compareTo(total) >= 0) {
            status = InvoiceStatus.PAID;
        } else if (amountPaid.signum() > 0) {
            status = InvoiceStatus.PARTIALLY_PAID;
        } else {
            status = InvoiceStatus.ISSUED;
        }
    }

    public BigDecimal getBalance() {
        return total.subtract(amountPaid);
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public Booking getBooking() {
        return booking;
    }

    public Guest getGuest() {
        return guest;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public String getDiscountReason() {
        return discountReason;
    }

    public BigDecimal getServicePercent() {
        return servicePercent;
    }

    public BigDecimal getServiceCharge() {
        return serviceCharge;
    }

    public BigDecimal getTaxPercent() {
        return taxPercent;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getAmountPaid() {
        return amountPaid;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public List<InvoiceLine> getLines() {
        return lines;
    }

    public List<Payment> getPayments() {
        return payments;
    }
}
