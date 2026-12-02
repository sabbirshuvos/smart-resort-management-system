-- One-time local setup. Run as a MySQL admin user:  mysql -u root -p < database/setup-mysql.sql
-- Replace the placeholder password before running, and use the same value for DB_PASSWORD in .env.

CREATE DATABASE IF NOT EXISTS srms_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'srms_user'@'localhost' IDENTIFIED BY 'CHANGE_ME_BEFORE_RUNNING';
GRANT ALL PRIVILEGES ON srms_db.* TO 'srms_user'@'localhost';
FLUSH PRIVILEGES;
