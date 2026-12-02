-- V10: Reviews, complaints and public contact messages (Phase 12 and public website).

CREATE TABLE reviews (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    guest_id    BIGINT        NOT NULL,
    booking_id  BIGINT        NOT NULL,
    rating      INT           NOT NULL,
    title       VARCHAR(100)  NOT NULL,
    comment     VARCHAR(1500) NOT NULL,
    status      VARCHAR(12)   NOT NULL DEFAULT 'PUBLISHED',
    admin_reply VARCHAR(500)  NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_reviews_booking UNIQUE (booking_id),
    KEY idx_reviews_status (status),
    CONSTRAINT fk_reviews_guest FOREIGN KEY (guest_id) REFERENCES guests (id) ON DELETE RESTRICT,
    CONSTRAINT fk_reviews_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE complaints (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    reference     VARCHAR(30)   NOT NULL,
    guest_id      BIGINT        NOT NULL,
    booking_id    BIGINT        NULL,
    category      VARCHAR(20)   NOT NULL,
    subject       VARCHAR(120)  NOT NULL,
    description   VARCHAR(1500) NOT NULL,
    status        VARCHAR(12)   NOT NULL DEFAULT 'OPEN',
    department_id BIGINT        NULL,
    response      VARCHAR(1000) NULL,
    resolved_by_user_id BIGINT  NULL,
    resolved_at   DATETIME(6)   NULL,
    created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_complaints_reference UNIQUE (reference),
    KEY idx_complaints_guest (guest_id),
    KEY idx_complaints_status (status),
    KEY idx_complaints_department (department_id),
    CONSTRAINT fk_complaints_guest FOREIGN KEY (guest_id) REFERENCES guests (id) ON DELETE RESTRICT,
    CONSTRAINT fk_complaints_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_complaints_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_complaints_resolver FOREIGN KEY (resolved_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE contact_messages (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100)  NOT NULL,
    email      VARCHAR(190)  NOT NULL,
    subject    VARCHAR(120)  NOT NULL,
    message    VARCHAR(2000) NOT NULL,
    handled    BIT(1)        NOT NULL DEFAULT b'0',
    created_at DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_contact_handled (handled)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
