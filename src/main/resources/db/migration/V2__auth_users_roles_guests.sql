-- V2: Authentication tables (roles, users, guests).
-- Boolean columns are BIT(1), which is what Hibernate expects for boolean fields on MySQL.

CREATE TABLE roles (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_roles_name UNIQUE (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

INSERT INTO roles (name) VALUES ('ADMIN'), ('MANAGER'), ('EMPLOYEE'), ('GUEST');

CREATE TABLE users (
    id                       BIGINT       NOT NULL AUTO_INCREMENT,
    email                    VARCHAR(190) NOT NULL,
    password_hash            VARCHAR(100) NOT NULL,
    full_name                VARCHAR(120) NOT NULL,
    role_id                  BIGINT       NOT NULL,
    enabled                  BIT(1)       NOT NULL DEFAULT b'1',
    password_change_required BIT(1)       NOT NULL DEFAULT b'0',
    failed_login_attempts    INT          NOT NULL DEFAULT 0,
    locked_until             DATETIME(6)  NULL,
    last_login_at            DATETIME(6)  NULL,
    created_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    KEY idx_users_role (role_id),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE guests (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    phone       VARCHAR(30)  NOT NULL,
    address     VARCHAR(255) NULL,
    nationality VARCHAR(60)  NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_guests_user UNIQUE (user_id),
    CONSTRAINT fk_guests_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
