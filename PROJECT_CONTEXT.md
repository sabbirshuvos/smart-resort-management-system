# PROJECT_CONTEXT.md: Smart Resort Management System (SRMS)

Read this file first at the start of every session. It is the single source of truth for decisions and conventions.
Update it whenever a decision changes. Progress lives in `PROGRESS.md`.

## 1. Purpose
A modern, role-based, web resort management system. Academic project and portfolio piece. Server-rendered (no SPA).

## 2. Technology (fixed)
| Area | Choice |
|---|---|
| Language / runtime | Java 21 (LTS) |
| Framework | Spring Boot 3.5.x (Maven) |
| Views | Thymeleaf + Bootstrap 5.3 + Bootstrap Icons + vanilla JS (no React/Angular) |
| Database | MySQL 8.x (8.4 LTS recommended), InnoDB, utf8mb4 |
| Migrations | Flyway (`src/main/resources/db/migration`) |
| ORM | Spring Data JPA / Hibernate (`ddl-auto: validate`) |
| Security | Spring Security 6 + thymeleaf-extras-springsecurity6 (added in Phase 3) |
| Charts | Chart.js (added in Phase 14) |
| Tests | JUnit 5, AssertJ, Spring Boot Test; H2 (MySQL mode) for context tests |

## 3. Architecture
Modular monolith, feature-based packages under `com.srms`:
`config, common, auth, user, room, booking, billing, guestservice, employee, attendance, task, feedback, notification, report, web`.

Each feature package uses the same sub-packages as it grows:
`controller, service, repository, entity, dto` (created when first needed).

Request flow: Browser -> (Security filters) -> Controller -> Service (`@Transactional`) -> Repository -> MySQL.

Rules:
- Controllers never touch repositories. Services hold business rules.
- Entities never go to templates directly. Use DTOs / view models.
- Every entity extends `com.srms.common.entity.BaseEntity` (id, createdAt, updatedAt).
- Validation: Bean Validation on DTOs + service-level rules. Throw `BusinessRuleException` for rule violations, `ResourceNotFoundException` for missing records.
- Money: `BigDecimal` / `DECIMAL(10,2)`. Never `double`. Snapshot prices onto bookings.
- Dates: `LocalDate` for stays, `LocalDateTime` (UTC) for timestamps.
- No secrets in source control. Use environment variables or the git-ignored `.env`.

## 4. Database conventions
- Tables: `snake_case`, plural (`bookings`). Columns: `snake_case`. PK: `id BIGINT AUTO_INCREMENT`.
- FKs: `<entity>_id`, default `ON DELETE RESTRICT`. Cascade only for pure child rows.
- Every table has `created_at`, `updated_at` (`DATETIME(6)`).
- Enums stored as `VARCHAR`. Map them as plain `String` columns (as `Role.name` does) or with `@JdbcTypeCode(SqlTypes.VARCHAR)`; do not rely on Hibernate's native MySQL enum type, because `ddl-auto: validate` would reject it.
- Boolean columns are `BIT(1)` (what Hibernate expects on MySQL).
- Flyway files: `V<n>__short_description.sql`. Never edit an applied migration; add a new one.
- Charset/collation: `utf8mb4` / `utf8mb4_unicode_ci`.

## 5. Configuration
- `application.yml`: shared settings and business settings (`srms.*`, bound by `AppProperties`).
- `application-dev.yml`: default profile, local MySQL, template caching off.
- `application-prod.yml`: everything from environment variables, secure cookies.
- `.env` (git-ignored): `DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD`. Template: `.env.example`.
- `SPRING_PROFILES_ACTIVE` selects the profile (default `dev`).

## 6. Roles and security (Phase 3, implemented)
`ADMIN`, `MANAGER`, `EMPLOYEE`, `GUEST` (`com.srms.user.entity.RoleName`). URL areas: `/admin/**`, `/manager/**`, `/employee/**`, `/guest/**`.
Least privilege: each area is open to exactly one role (admin cannot enter `/manager/**`).
Ownership checks in services (later phases): guest -> own data, employee -> assigned tasks, manager -> own department.

Security rules in force:
- Login by email at `/login` (form login, field names `email` / `password`). Generic error message; email lookup is case-insensitive; emails stored lower-case.
- Passwords: BCrypt strength 12. Policy in `PasswordRules` (8+ chars, max 72 bytes, a letter and a digit). Never stored or logged in plain text.
- Lockout: 5 failed attempts lock the account for 15 minutes (`srms.security.*`). Logic lives in `User.recordFailedLogin`.
- Registration creates GUEST accounts only; the role is never read from the request.
- First admin is seeded from `SRMS_ADMIN_EMAIL` / `SRMS_ADMIN_PASSWORD` (`AdminSeeder`, not active in the `test` profile). `password_change_required = true`, so the admin must set a new password at first login (`PasswordChangeRequiredFilter`).
- Post-login target comes from the role only (no open redirect). Logout is POST only.
- CSRF enabled everywhere. CSP restricts scripts/styles/fonts to self + jsDelivr + Google Fonts. Session timeout 30 min, HttpOnly + SameSite=Lax cookies (Secure in prod).
- `/dev/**` is open only in the `dev` profile and denied otherwise.
- Security events are logged without passwords; they move to `audit_logs` in Phase 13.
- Templates get `displayName`, `roleLabel`, `currentRole`, `dashboardPath`, `userInitials` from `CurrentUserAdvice`.

## 7. UI design system
- Palette (tokens in `static/css/tokens.css`): deep navy `#0B1F3A`, warm ivory `#FAF6EC`, soft gold `#C9A96A`, neutrals.
- Type: Playfair Display (headings h1-h3), Inter (body, tables, forms).
- CSS files: `tokens.css` (variables), `base.css` (Bootstrap theme), `layout.css` (header/footer/dashboard shell), `components.css` (cards, badges, toasts, empty/loading), `landing.css` (public pages).
- Templates: `layout/public.html`, `layout/dashboard.html` (fragment layouts), `fragments/` (head, brand, chrome, feedback).
- Dashboard page pattern: pass the nav list and content via `~{::#page-nav}` and `~{::#page-content}`.
- Public page pattern: pass `~{::main}`.
- Flash messages: `successMessage` / `errorMessage` flash attributes render as toasts.
- Accessibility floor: skip link, visible focus ring, AA contrast, reduced-motion respected, labelled controls.

## 8. Working agreements
- One phase at a time. Do not rewrite unrelated files. Keep existing features working.
- Every phase ends with: file list, run steps, test steps, and an update to `PROGRESS.md`.
- Payments are a safe demo workflow only. Never store card or bank data.

## 9. Working assumptions (confirm before the phase that needs them)
- Single `ADMIN` role covers Admin / Super Admin (confirmed in Phase 3).
- One manager per department via `departments.manager_employee_id` (Phase 8).
- Booking confirmation and cancellation window (24h free cancellation, `srms.booking.free-cancellation-hours`) to be confirmed in Phase 6.
- Tax 10% and service charge 5% are placeholders in `srms.billing.*`, editable later by Admin (Phase 7).

## 10. Dependency notes
- Bootstrap/Icons/Google Fonts load from CDNs (pinned versions, no SRI yet). Self-hosting is a possible hardening step in Phase 15.
- `users.full_name` holds every account's display name (guests and staff). `guests` only stores guest-specific data (phone, address, nationality).
- Email verification and "forgot password" are deferred; an admin resets passwords in v1.

## 11. Rooms and public website (Phases 4 and 5, implemented)
- Tables: `room_categories` (4 seeded), `facilities` (12 seeded), `rooms`, `room_facilities`, `room_images` (migration V3).
- `Room.status` is ACTIVE / MAINTENANCE / INACTIVE (stored as text, `RoomStatus` enum in code). Only ACTIVE rooms are public and bookable. "Deactivate" = INACTIVE; rooms are never deleted.
- Room numbers are trimmed, upper-cased and unique (case-insensitive, enforced in service and by a database constraint).
- Images: JPG/PNG/WebP only, checked by file content, max 5 MB each and 6 per room, stored as `uploads/rooms/<uuid>.<ext>` and served from `/uploads/**` (`FileStorageService`).
- Entities are never sent to templates: services return DTO records (`RoomCardView`, `RoomDetailView`, `AdminRoomRow`, ...) built by `RoomViewMapper` inside a transaction (open-in-view is off).
- Searches use `RoomSpecifications` (all filters optional). Public pages: `/`, `/rooms`, `/rooms/{id}`. Admin pages: `/admin/rooms/**`.
- Public search ignores booking dates for availability until bookings exist (Stage 2 adds the overlap check).
- "Book now" goes through `/book`: signed-out visitors are sent to login and return afterwards (`BookingIntent` kept in the session, target built only from room id and dates). `srms.booking.enabled=false` until the booking form ships.
- Site details and currency symbol live in `srms.site.*` (application.yml) and are available to templates as `site`.
- Sample data: `DemoRoomSeeder` (dev profile only, and only when `SRMS_DEMO_DATA=true`) creates 8 rooms if none exist.
- Rooms without a photo show a tinted placeholder (tone from the category).

## 12. Phases 6-15 (implemented, not yet compiled or run)
- Migrations V4-V11 only add tables; never edit V1-V11 once applied.
- **Booking:** PENDING -> CONFIRMED / REJECTED (admin), CONFIRMED -> CHECKED_IN -> CHECKED_OUT, CANCELLED. CONFIRMED and CHECKED_IN block a room; a stay holds check-in up to but not including check-out. `BookingService.create/approve` lock the room row (`findByIdForUpdate`) before the overlap query. Price per night is snapshotted. Guests cancel free until `srms.booking.free-cancellation-hours` before check-in.
- **Events:** `BookingEvent` is published synchronously; `BillingBookingListener` creates the invoice on CONFIRMED and voids it on cancellation (refund record if money was paid); notifications are created in the same transaction.
- **Billing:** `BillingCalculator`: discount off the subtotal, service charge on that, tax on (discounted subtotal + service charge). Percentages are snapshotted on each invoice from `billing_settings`. Payments: CASH plus CARD_DEMO, BANK_DEMO, MOBILE_DEMO (demo labels only); references that look like card numbers are rejected. Overpayment is refused. History is never deleted.
- **Staff scope:** `EmployeeService.requireAccessible/scopeDepartment` is the single rule: Admin all; Manager own department (others reported as not found); Employee self.
- **Shared controllers:** `/admin|/manager|/employee/...` paths map to one controller that derives `base` from the principal's role (tasks, service requests, shifts, leave, complaints, reports).
- **Guest ownership:** every guest lookup goes through `...User_Id` queries; foreign records answer 404.
- **Codes:** `CodeGenerator` + `code_sequences` give booking references, invoice numbers and `EMP-0001` ids.
- **Reports:** `ReportService` reads real rows; `static/js/charts.js` draws any `canvas[data-chart]`. CSV export neutralises spreadsheet formulas (`Csv`).
- **Thymeleaf notes:** `th:replace` outranks `th:if` on the same element (wrap in `th:block`); build dynamic links as `@{${base + '/x'}}`.
- **Public pages added:** `/about`, `/services`, `/reviews`, `/contact` (honeypot field `website`).
- **Known gaps:** see README "Known limitations".
