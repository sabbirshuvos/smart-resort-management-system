-- V8: Tasks (Phase 10).

CREATE TABLE tasks (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    title              VARCHAR(150)  NOT NULL,
    description        VARCHAR(1000) NULL,
    priority           VARCHAR(10)   NOT NULL,
    status             VARCHAR(15)   NOT NULL,
    due_date           DATE          NULL,
    assigned_to_id     BIGINT        NOT NULL,
    department_id      BIGINT        NULL,
    room_id            BIGINT        NULL,
    created_by_user_id BIGINT        NOT NULL,
    completed_at       DATETIME(6)   NULL,
    created_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_tasks_assignee (assigned_to_id),
    KEY idx_tasks_status (status),
    KEY idx_tasks_department (department_id),
    CONSTRAINT fk_tasks_assignee FOREIGN KEY (assigned_to_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_tasks_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_tasks_room FOREIGN KEY (room_id) REFERENCES rooms (id) ON DELETE RESTRICT,
    CONSTRAINT fk_tasks_creator FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE task_notes (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    task_id        BIGINT       NOT NULL,
    author_user_id BIGINT       NOT NULL,
    note           VARCHAR(500) NOT NULL,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_task_notes_task (task_id),
    CONSTRAINT fk_task_notes_task FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_notes_author FOREIGN KEY (author_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
