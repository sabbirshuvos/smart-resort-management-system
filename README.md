# Smart Resort Management System (SRMS)

**[Open the live resort demo ↗](https://smart-resort-production.up.railway.app/)** · [Browse rooms](https://smart-resort-production.up.railway.app/rooms) · [Create a guest account](https://smart-resort-production.up.railway.app/register) · [Sign in](https://smart-resort-production.up.railway.app/login)

[![Resort tests](https://github.com/sabbirshuvos/smart-resort-management-system/actions/workflows/checks.yml/badge.svg?branch=main)](https://github.com/sabbirshuvos/smart-resort-management-system/actions/workflows/checks.yml) · [Portfolio case study](https://sabbirshuvos.github.io/#resort)

[![Smart Resort demo, showing the pool at sunset](src/main/resources/static/img/retreat.webp)](https://smart-resort-production.up.railway.app/)

Search for a room by date and guest count, save your favourites, and estimate the total with tax and service charges. Sign in as a guest to request a booking. An admin can approve the request and issue a sample invoice.

> **Demo only.** The rooms and images are illustrative. No real stay is reserved and no money is collected.

The demo runs on Railway from this repository’s `main` branch. Spring Boot 3.5, Thymeleaf and MySQL power both the guest website and staff dashboards. See [Project context](PROJECT_CONTEXT.md) for the architecture.

## Features

- **Public site:** home, room search with real availability, room details, services, guest reviews, about, contact form (stored for admins).
- **Guests:** register, book rooms (pending until approved), booking history, free cancellation window, invoices and demo payments, request resort services during a stay, leave reviews after check-out, file complaints, notifications.
- **Admin:** bookings (approve / reject / cancel / check-in / check-out), billing (discounts, charges, payments, tax and service-charge settings), employees and departments, shifts, attendance, leave, tasks, service catalogue and requests, reviews, complaints, contact messages, announcements, reports with CSV export, audit log.
- **Manager:** same tools, limited to their own department; department reports.
- **Employee:** own tasks, schedule, attendance (clock in/out), leave requests, service requests, notifications.
- Money uses `BigDecimal`; overlapping confirmed bookings are blocked by a room-row lock plus an overlap query; passwords use BCrypt; CSRF is on; payments are a **demo workflow only** (no card data is ever collected or stored).

## Requirements

Use JDK 21, Maven 3.9+ and MySQL 8.x for local development. Bootstrap and Chart.js load from a CDN. Fonts and icons are bundled with the app.

## Setup
1. Create the database and user: edit the password in `database/setup-mysql.sql`, then run `mysql -u root -p < database/setup-mysql.sql`.
2. Copy `.env.example` to `.env` and set `DB_PASSWORD` plus `SRMS_ADMIN_EMAIL` / `SRMS_ADMIN_PASSWORD` (first admin; the password must be changed at first login). Never commit `.env`.
3. Start: `mvn spring-boot:run`. Flyway applies V1-V11 automatically.

## Environment variables

`DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD`, `SRMS_ADMIN_EMAIL, SRMS_ADMIN_PASSWORD, SRMS_ADMIN_NAME`, `SRMS_DEMO_DATA` (dev only, 8 sample rooms), `UPLOAD_DIR`, `SPRING_PROFILES_ACTIVE`.

For a hosted demo, `SRMS_SHOWCASE_ENABLED=true` enables demo labels and performs a one-time setup on the `prod` profile. An empty catalogue receives eight sample rooms, including room 102 under maintenance. Existing rooms are left intact.

Business settings live in `application.yml` under `srms.*` (free cancellation hours = 24, default tax 10 %, service charge 5 %, site address/phone/email). Tax and service charge can be changed later at **Admin > Billing > Settings**; changes affect new invoices only.

## First admin and first staff
1. Sign in with the seeded admin and set a new password.
2. Admin > Departments: create departments.
3. Admin > Employees: create Managers and Employees (ids look like `EMP-0001`; a temporary password is set and must be changed at first login). The first manager of a department becomes its manager.
4. Admin > Rooms: add rooms (or set `SRMS_DEMO_DATA=true` in dev). Admin > Services: add the service catalogue.

## Tests

All 88 tests passed for [the demo release](https://github.com/sabbirshuvos/smart-resort-management-system/commit/6e4802bc34e5165f27371f91c13aad4095b91a99). A separate local MySQL check covered guest registration, booking approval, invoice creation and overlapping dates.

`mvn clean test` (H2 in MySQL mode, no MySQL needed). New test classes:
`BillingCalculatorTest`, `BookingBillingFlowTest` (overlap, availability, approval, invoice, payments, refund on cancel, ownership), `RoleAccessTest` (URL roles, CSRF, guest ownership, public pages), `StaffScopeAndLeaveTest` (employee codes, manager department scope, leave approval cancelling shifts), `MigrationFilesTest` (file naming, no destructive SQL).
**Not covered by automated tests:** the MySQL migrations themselves (H2 builds the schema with Flyway off), every page's rendering, tasks and service-request flows, feedback, reports and CSV export, announcements. Check those by hand using the list below.

## Verify locally
1. `mvn clean test` and read any failure.
2. Start against a **fresh** MySQL database and confirm `SELECT version, success FROM flyway_schema_history;` shows V1-V11 with success = 1 (Hibernate `validate` also checks the entities against the schema at startup).
3. Walk the flow: register a guest, request a booking, approve it as admin, check the invoice appears, record a payment, check in / out, request a service, leave a review; create a task as admin and see it as the employee; request leave as employee and approve it as manager; open Reports and export CSV; open the audit log.

## Backup and restore
Backup: `mysqldump -u srms_user -p --single-transaction --routines srms_db > srms_backup.sql` and copy the `uploads` folder. Restore into an empty database: `mysql -u srms_user -p srms_db < srms_backup.sql`.
Always back up before upgrading. Rolling back V4-V11 means restoring that backup (Flyway has no automatic undo).

## Known limitations

- No admin walk-in booking creation; staff handle guest-made bookings only.
- The existing room module does not write audit entries yet.
- Payments are a demo; no gateway, no real card handling.
- No email sending or password-reset by email (admins reset passwords).
- The home page does not show featured reviews (they are on /reviews).

## Architecture

```mermaid
flowchart LR
    Guest[Guest portal] --> Access[Spring Security]
    Staff[Staff dashboard] --> Access
    Access --> Service[Booking and billing services]
    Service --> DB[(MySQL)]
    Flyway[Flyway migrations] --> DB
```
