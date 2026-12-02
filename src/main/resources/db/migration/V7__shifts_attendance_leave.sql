-- V7: Shifts, attendance and leave (Phase 9).

CREATE TABLE shifts (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    employee_id        BIGINT       NOT NULL,
    shift_date         DATE         NOT NULL,
    start_time         TIME         NOT NULL,
    end_time           TIME         NOT NULL,
    label              VARCHAR(40)  NOT NULL,
    notes              VARCHAR(200) NULL,
    status             VARCHAR(15)  NOT NULL DEFAULT 'SCHEDULED',
    created_by_user_id BIGINT       NOT NULL,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_shifts_employee_date (employee_id, shift_date),
    KEY idx_shifts_date (shift_date),
    CONSTRAINT fk_shifts_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_shifts_creator FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_shifts_times CHECK (end_time > start_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE attendance_records (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    employee_id   BIGINT      NOT NULL,
    work_date     DATE        NOT NULL,
    check_in_at   DATETIME(6) NOT NULL,
    check_out_at  DATETIME(6) NULL,
    status        VARCHAR(10) NOT NULL,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_attendance_employee_date UNIQUE (employee_id, work_date),
    KEY idx_attendance_date (work_date),
    CONSTRAINT fk_attendance_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE leave_requests (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    employee_id        BIGINT       NOT NULL,
    leave_type         VARCHAR(15)  NOT NULL,
    start_date         DATE         NOT NULL,
    end_date           DATE         NOT NULL,
    days               INT          NOT NULL,
    reason             VARCHAR(300) NOT NULL,
    status             VARCHAR(15)  NOT NULL DEFAULT 'PENDING',
    decided_by_user_id BIGINT       NULL,
    decision_note      VARCHAR(300) NULL,
    decided_at         DATETIME(6)  NULL,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_leave_employee (employee_id),
    KEY idx_leave_status (status),
    KEY idx_leave_dates (start_date, end_date),
    CONSTRAINT fk_leave_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_leave_decider FOREIGN KEY (decided_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_leave_dates CHECK (end_date >= start_date AND days > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
