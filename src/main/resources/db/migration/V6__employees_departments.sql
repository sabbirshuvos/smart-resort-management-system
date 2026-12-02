-- V6: Departments and employees (Phase 8). One manager per department.

CREATE TABLE departments (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    name                VARCHAR(80)  NOT NULL,
    description         VARCHAR(255) NULL,
    manager_employee_id BIGINT       NULL,
    active              BIT(1)       NOT NULL DEFAULT b'1',
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_departments_name UNIQUE (name),
    CONSTRAINT uq_departments_manager UNIQUE (manager_employee_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO departments (name, description) VALUES
    ('Front Office', 'Reception, check-in and guest relations.'),
    ('Housekeeping', 'Room cleaning, laundry and turn-down service.'),
    ('Food & Beverage', 'Restaurant, room dining and bar.'),
    ('Maintenance', 'Repairs, utilities and facilities upkeep.'),
    ('Security', 'Guest and property safety.');

CREATE TABLE employees (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    user_id           BIGINT       NOT NULL,
    employee_code     VARCHAR(20)  NOT NULL,
    department_id     BIGINT       NULL,
    job_title         VARCHAR(80)  NOT NULL,
    phone             VARCHAR(30)  NULL,
    emergency_contact VARCHAR(120) NULL,
    hire_date         DATE         NOT NULL,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_employees_user UNIQUE (user_id),
    CONSTRAINT uq_employees_code UNIQUE (employee_code),
    KEY idx_employees_department (department_id),
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_employees_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

ALTER TABLE departments
    ADD CONSTRAINT fk_departments_manager FOREIGN KEY (manager_employee_id) REFERENCES employees (id) ON DELETE RESTRICT;
