-- V5: Billing (Phase 7): settings, invoices, invoice lines and payments (demo workflow, no card data).

CREATE TABLE billing_settings (
    id                     BIGINT       NOT NULL AUTO_INCREMENT,
    tax_percent            DECIMAL(5,2) NOT NULL,
    service_charge_percent DECIMAL(5,2) NOT NULL,
    created_at             DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at             DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT chk_billing_settings CHECK (tax_percent >= 0 AND tax_percent <= 100
        AND service_charge_percent >= 0 AND service_charge_percent <= 100)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO billing_settings (tax_percent, service_charge_percent) VALUES (10.00, 5.00);

CREATE TABLE invoices (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    invoice_number     VARCHAR(30)   NOT NULL,
    booking_id         BIGINT        NOT NULL,
    guest_id           BIGINT        NOT NULL,
    status             VARCHAR(20)   NOT NULL,
    subtotal           DECIMAL(10,2) NOT NULL,
    discount_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    discount_reason    VARCHAR(200)  NULL,
    service_percent    DECIMAL(5,2)  NOT NULL,
    service_charge     DECIMAL(10,2) NOT NULL,
    tax_percent        DECIMAL(5,2)  NOT NULL,
    tax_amount         DECIMAL(10,2) NOT NULL,
    total              DECIMAL(10,2) NOT NULL,
    amount_paid        DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    issued_at          DATETIME(6)   NOT NULL,
    created_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_invoices_number UNIQUE (invoice_number),
    CONSTRAINT uq_invoices_booking UNIQUE (booking_id),
    KEY idx_invoices_guest (guest_id),
    KEY idx_invoices_status (status),
    CONSTRAINT fk_invoices_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_invoices_guest FOREIGN KEY (guest_id) REFERENCES guests (id) ON DELETE RESTRICT,
    CONSTRAINT chk_invoices_amounts CHECK (subtotal >= 0 AND discount_amount >= 0 AND total >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE invoice_lines (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    invoice_id  BIGINT        NOT NULL,
    line_type   VARCHAR(20)   NOT NULL,
    description VARCHAR(200)  NOT NULL,
    quantity    INT           NOT NULL,
    unit_price  DECIMAL(10,2) NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_invoice_lines_invoice (invoice_id),
    CONSTRAINT fk_invoice_lines_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT chk_invoice_lines CHECK (quantity > 0 AND unit_price >= 0 AND amount >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE payments (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    invoice_id          BIGINT        NOT NULL,
    payment_type        VARCHAR(10)   NOT NULL,
    method              VARCHAR(20)   NOT NULL,
    amount              DECIMAL(10,2) NOT NULL,
    reference           VARCHAR(60)   NULL,
    note                VARCHAR(200)  NULL,
    recorded_by_user_id BIGINT        NOT NULL,
    paid_at             DATETIME(6)   NOT NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_payments_invoice (invoice_id),
    KEY idx_payments_paid_at (paid_at),
    CONSTRAINT fk_payments_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_user FOREIGN KEY (recorded_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_payments_amount CHECK (amount > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
