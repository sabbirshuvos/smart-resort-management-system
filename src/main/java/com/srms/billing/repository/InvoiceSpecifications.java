package com.srms.billing.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.srms.billing.entity.Invoice;
import com.srms.billing.entity.InvoiceStatus;

public final class InvoiceSpecifications {

    private InvoiceSpecifications() {
    }

    public static Specification<Invoice> hasStatus(InvoiceStatus status) {
        return status == null ? (r, q, cb) -> cb.conjunction() : (r, q, cb) -> cb.equal(r.get("status"), status);
    }

    /** Matches the invoice number, the booking reference or the guest's name or email. */
    public static Specification<Invoice> matches(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return (r, q, cb) -> cb.conjunction();
        }
        String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (r, q, cb) -> {
            var user = r.join("guest").join("user");
            return cb.or(
                    cb.like(cb.lower(r.get("invoiceNumber")), pattern, '\\'),
                    cb.like(cb.lower(r.get("booking").get("reference")), pattern, '\\'),
                    cb.like(cb.lower(user.get("fullName")), pattern, '\\'),
                    cb.like(cb.lower(user.get("email")), pattern, '\\'));
        };
    }
}
