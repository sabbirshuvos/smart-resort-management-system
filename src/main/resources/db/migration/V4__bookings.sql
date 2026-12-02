-- V4: Bookings (Phase 6) and the shared code sequence table (booking, invoice and employee codes).

CREATE TABLE code_sequences (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(30) NOT NULL,
    next_value BIGINT      NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_code_sequences_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO code_sequences (name, next_value) VALUES
    ('BOOKING', 1), ('INVOICE', 1), ('EMPLOYEE', 1), ('COMPLAINT', 1), ('SERVICE_REQUEST', 1);

CREATE TABLE bookings (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    reference           VARCHAR(30)   NOT NULL,
    guest_id            BIGINT        NOT NULL,
    room_id             BIGINT        NOT NULL,
    check_in            DATE          NOT NULL,
    check_out           DATE          NOT NULL,
    guest_count         INT           NOT NULL,
    nights              INT           NOT NULL,
    price_per_night     DECIMAL(10,2) NOT NULL,
    room_total          DECIMAL(10,2) NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    special_requests    VARCHAR(500)  NULL,
    decision_note       VARCHAR(500)  NULL,
    decided_by_user_id  BIGINT        NULL,
    decided_at          DATETIME(6)   NULL,
    cancelled_at        DATETIME(6)   NULL,
    checked_in_at       DATETIME(6)   NULL,
    checked_out_at      DATETIME(6)   NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_bookings_reference UNIQUE (reference),
    KEY idx_bookings_guest (guest_id),
    KEY idx_bookings_room_dates (room_id, check_in, check_out),
    KEY idx_bookings_status (status),
    CONSTRAINT fk_bookings_guest FOREIGN KEY (guest_id) REFERENCES guests (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_decided_by FOREIGN KEY (decided_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_bookings_dates CHECK (check_out > check_in),
    CONSTRAINT chk_bookings_amounts CHECK (price_per_night >= 0 AND room_total >= 0 AND nights > 0 AND guest_count > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
