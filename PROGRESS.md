# PROGRESS.md

Last updated: Phases 6-15 delivered in one package (NOT compiled or run by the author)

## Phase status
| Phase | Scope | Status |
|---|---|---|
| 1 | Planning (architecture, ER, tables, roadmap) | Done |
| 2 | Project foundation | Done, verified on the developer's Windows machine (tests, MySQL 8.0, Flyway V1, app start) |
| 3 | Auth and security | Done, running on the developer's machine |
| 4 | Public website and room browsing | Stage 1 delivered, pending run check |
| 5 | Room management | Stage 1 delivered, pending run check |
| 6 | Booking engine | Code written, **not compiled or run**; needs local verification |
| 7 | Billing and payments | Code written, **not compiled or run**; needs local verification |
| 8 | Employee and department management | Code written, **not compiled or run**; needs local verification |
| 9 | Shifts, attendance and leave | Code written, **not compiled or run**; needs local verification |
| 10 | Task management | Code written, **not compiled or run**; needs local verification |
| 11 | Guest services | Code written, **not compiled or run**; needs local verification |
| 12 | Feedback and complaints | Code written, **not compiled or run**; needs local verification |
| 13 | Notifications, announcements, audit logs | Code written, **not compiled or run**; needs local verification |
| 14 | Reports and dashboards | Code written, **not compiled or run**; needs local verification |
| 15 | Testing, security review, polish, docs | Code written, **not compiled or run**; needs local verification |

## Phase 3 deliverables
- [x] Migration `V2__auth_users_roles_guests.sql` (roles with 4 seeded rows, users, guests)
- [x] Entities `Role`, `User`, `Guest`, enum `RoleName`; repositories; `UserService`
- [x] Spring Security: form login by email, POST logout, CSRF, CSP and default security headers, role-based URL rules, method security enabled
- [x] BCrypt (strength 12) password hashing and password policy (`PasswordRules`, `@StrongPassword`)
- [x] Account lockout (5 attempts, 15 minutes) via `LoginAttemptService` and `LoginFailureHandler`
- [x] Guest registration (`/register`), role forced to GUEST
- [x] Admin seed from environment (`AdminSeeder`), forced password change (`PasswordChangeRequiredFilter`)
- [x] Role-based redirect after login, `/dashboard` dispatcher
- [x] Four placeholder dashboards, shared sidebar menu (`fragments/nav`), 403 page
- [x] Change password page (`/account/password`) for every role
- [x] Tests: password rules, login tracking, initials, and `AuthFlowTest` (registration, CSRF, duplicate email, weak password, login, lockout, role access, forced change, seed)

## Changes to Phase 2 files (minimal)
`pom.xml`, `application.yml`, `application-test.yml`, `layout/dashboard.html` (sign-out button), `fragments/chrome.html` and `public/index.html` (live sign-in links), `components.css` and `landing.css` (appended rules), `.env.example`, `README.md`, `PROJECT_CONTEXT.md`.

## Deviations from the Phase 3 plan
- `users` has a `full_name` column and `guests` does not (one place for display names). Guests keep phone, address, nationality.
- Failed logins are counted in `LoginFailureHandler` instead of an event listener (fewer moving parts).
- Role names are stored and mapped as plain strings (safe with `ddl-auto: validate` on MySQL).

## Known limitations
- Not compiled or run in the authoring sandbox (no Maven access there). First run on the developer machine is the real check.
- No email verification or password reset by email (admin resets in v1; staff management arrives in Phase 8).
- Public header still shows a disabled "Rooms" link until Phase 4.
- Bootstrap, icons and fonts load from CDNs.

## Decisions log
| Phase | Decision |
|---|---|
| 2 | Flyway owns the schema; Hibernate runs with `ddl-auto: validate` |
| 2 | Feature-based packages; `package-info.java` documents each |
| 3 | Least-privilege URL rules; admin cannot enter other roles' areas |
| 3 | Login by email only; generic login error; lockout 5 / 15 min |
| 3 | Seeded admin must change password at first login |
| 3 | Tests use H2 with `create-drop`; `AdminSeeder` is off in the `test` profile |

## Stage 1 deliverables (Phases 4 and 5)
- [x] Migration `V3__rooms.sql`; entities, repositories, specifications, DTOs, services
- [x] Admin: room list with search/filters/sorting/pagination, add, edit, view, deactivate/activate, image upload/delete/main photo, duplicate room-number protection
- [x] Public: new home page (hero, date search, categories, featured rooms, facilities, gallery, contact), `/rooms` search with filters and pagination, `/rooms/{id}` details with price estimate
- [x] Booking gate: signed-out visitors sign in first and return to the room (`/book`, `BookingIntent`)
- [x] Admin dashboard room statistics
- [x] Dev-only sample data seeder (`SRMS_DEMO_DATA=true`)
- [x] Tests: image storage, room management, public search, access control, booking gate, demo seeder

## Phases 6-15 (single delivery)
- [x] Flyway V4-V11 (bookings, billing, employees/departments, shifts/attendance/leave, tasks, guest services, feedback, notifications/announcements/audit). V1-V3 untouched.
- [x] Booking engine with admin approval, overlap prevention, availability in room search, cancellation window
- [x] Invoices, discounts, charges, tax and service charge, demo payments, refund records on cancellation
- [x] Employees (EMP-0001 ids), departments, manager department scope, profiles
- [x] Shifts, attendance, leave approval (approval cancels shifts)
- [x] Tasks, resort services and requests, reviews, complaints, contact messages
- [x] Notifications, announcements, audit log
- [x] Role dashboards on real data, reports with Chart.js and CSV export
- [x] Tests written: see README. **Not executed.**
- [ ] Local verification of compile, tests, MySQL migrations and page rendering (owner)

## Next step (superseded)
Stage 2 (Phase 6): booking management. Adds V4 bookings table, guest booking form and history, admin approve/reject, overlap prevention, cancellation rules, historical price snapshot, real availability in room search, and turns on `srms.booking.enabled`.
