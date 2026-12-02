-- V9: Resort services and guest service requests (Phase 11).

CREATE TABLE service_items (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100)  NOT NULL,
    category      VARCHAR(20)   NOT NULL,
    description   VARCHAR(500)  NULL,
    price         DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    department_id BIGINT        NOT NULL,
    active        BIT(1)        NOT NULL DEFAULT b'1',
    created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_service_items_name UNIQUE (name),
    KEY idx_service_items_department (department_id),
    CONSTRAINT fk_service_items_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT chk_service_items_price CHECK (price >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO service_items (name, category, description, price, department_id)
SELECT 'Room cleaning', 'HOUSEKEEPING', 'Extra cleaning of your room.', 0.00, d.id FROM departments d WHERE d.name = 'Housekeeping';
INSERT INTO service_items (name, category, description, price, department_id)
SELECT 'Laundry (per bag)', 'LAUNDRY', 'Wash and fold, returned within 24 hours.', 500.00, d.id FROM departments d WHERE d.name = 'Housekeeping';
INSERT INTO service_items (name, category, description, price, department_id)
SELECT 'Breakfast in room', 'FOOD', 'Continental breakfast served in your room.', 800.00, d.id FROM departments d WHERE d.name = 'Food & Beverage';
INSERT INTO service_items (name, category, description, price, department_id)
SELECT 'Airport transfer', 'TRANSPORT', 'Private car to or from the airport.', 2500.00, d.id FROM departments d WHERE d.name = 'Front Office';
INSERT INTO service_items (name, category, description, price, department_id)
SELECT 'Maintenance visit', 'ROOM_SERVICE', 'Report something broken in your room.', 0.00, d.id FROM departments d WHERE d.name = 'Maintenance';

CREATE TABLE service_requests (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    reference       VARCHAR(30)   NOT NULL,
    guest_id        BIGINT        NOT NULL,
    booking_id      BIGINT        NOT NULL,
    service_item_id BIGINT        NOT NULL,
    department_id   BIGINT        NOT NULL,
    quantity        INT           NOT NULL,
    unit_price      DECIMAL(10,2) NOT NULL,
    notes           VARCHAR(300)  NULL,
    status          VARCHAR(15)   NOT NULL,
    assigned_to_id  BIGINT        NULL,
    completed_at    DATETIME(6)   NULL,
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_service_requests_reference UNIQUE (reference),
    KEY idx_service_requests_guest (guest_id),
    KEY idx_service_requests_department (department_id, status),
    KEY idx_service_requests_assignee (assigned_to_id),
    CONSTRAINT fk_service_requests_guest FOREIGN KEY (guest_id) REFERENCES guests (id) ON DELETE RESTRICT,
    CONSTRAINT fk_service_requests_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_service_requests_item FOREIGN KEY (service_item_id) REFERENCES service_items (id) ON DELETE RESTRICT,
    CONSTRAINT fk_service_requests_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_service_requests_assignee FOREIGN KEY (assigned_to_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT chk_service_requests CHECK (quantity > 0 AND unit_price >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
