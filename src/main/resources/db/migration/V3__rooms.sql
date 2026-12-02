-- V3: Rooms, categories, facilities and images.

CREATE TABLE room_categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(60)  NOT NULL,
    description VARCHAR(255) NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_room_categories_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO room_categories (name, description, sort_order) VALUES
    ('Standard Room', 'Comfortable, well-equipped rooms for short stays.', 1),
    ('Premium Room', 'Extra space and refined comforts.', 2),
    ('Deluxe Room', 'Spacious rooms with upgraded amenities.', 3),
    ('Family Suite', 'Generous space for families and small groups.', 4);

CREATE TABLE facilities (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(60) NOT NULL,
    icon       VARCHAR(40) NOT NULL DEFAULT 'bi-check2-circle',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_facilities_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

INSERT INTO facilities (name, icon) VALUES
    ('Free Wi-Fi', 'bi-wifi'),
    ('Air conditioning', 'bi-snow'),
    ('Breakfast included', 'bi-cup-hot'),
    ('Swimming pool', 'bi-water'),
    ('Flat-screen TV', 'bi-tv'),
    ('Mini fridge', 'bi-thermometer-snow'),
    ('Private balcony', 'bi-door-open'),
    ('Free parking', 'bi-car-front'),
    ('Room service', 'bi-bell'),
    ('Work desk', 'bi-laptop'),
    ('In-room safe', 'bi-safe'),
    ('Fitness center', 'bi-heart-pulse');

CREATE TABLE rooms (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    room_number     VARCHAR(20)   NOT NULL,
    category_id     BIGINT        NOT NULL,
    description     VARCHAR(2000) NULL,
    price_per_night DECIMAL(10,2) NOT NULL,
    max_guests      INT           NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_rooms_room_number UNIQUE (room_number),
    KEY idx_rooms_category (category_id),
    KEY idx_rooms_status (status),
    CONSTRAINT fk_rooms_category FOREIGN KEY (category_id) REFERENCES room_categories (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE room_facilities (
    room_id     BIGINT NOT NULL,
    facility_id BIGINT NOT NULL,
    PRIMARY KEY (room_id, facility_id),
    KEY idx_room_facilities_facility (facility_id),
    CONSTRAINT fk_room_facilities_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE CASCADE,
    CONSTRAINT fk_room_facilities_facility FOREIGN KEY (facility_id) REFERENCES facilities (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE room_images (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    room_id    BIGINT       NOT NULL,
    file_name  VARCHAR(100) NOT NULL,
    is_primary BIT(1)       NOT NULL DEFAULT b'0',
    sort_order INT          NOT NULL DEFAULT 0,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_room_images_room (room_id),
    CONSTRAINT fk_room_images_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
