-- V1: Foundation baseline.
-- Domain tables are added by later migrations, one feature phase at a time.
-- Rule: never edit a migration that has already been applied. Add a new V<n>__description.sql instead.

CREATE TABLE app_info (
    info_key   VARCHAR(64)  NOT NULL,
    info_value VARCHAR(255) NOT NULL,
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (info_key)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

INSERT INTO app_info (info_key, info_value) VALUES
    ('project', 'Smart Resort Management System'),
    ('foundation_phase', '2');
