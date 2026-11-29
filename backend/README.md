# TS-SC backend

Spring Boot REST API, Spring Security, MySQL/Spring Data JPA, Flyway, email notifications, and the existing in-process OR-Tools solver.

## Configuration

Set these variables in the backend process environment:

| Variable | Purpose |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | MySQL connection; credentials stay on the server |
| `JWT_SECRET` | Base64 encoded random signing key, at least 32 decoded bytes |
| `JWT_ACCESS_SECONDS` | Access token lifetime (default 600 seconds) |
| `AUTH_COOKIE_SECURE` | `true` in production; set `false` only for local HTTP |
| `ADMIN_PROVISION_SECRET` | Long random secret for one-time first-admin provisioning |
| `CORS_ALLOWED_ORIGINS` | Comma-separated frontend origins |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, `SMTP_AUTH`, `SMTP_STARTTLS`, `FROM_EMAIL` | Existing email service configuration |

For local MySQL, create the database and user first:

```sql
CREATE DATABASE tssc CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'tssc'@'localhost' IDENTIFIED BY 'local-dev-password';
GRANT ALL PRIVILEGES ON tssc.* TO 'tssc'@'localhost';
```

Set `DB_URL=jdbc:mysql://localhost:3306/tssc?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`, `DB_USER=tssc`, and `DB_PASSWORD` to the local password before starting. Copy `.env.example` as a reference, then supply values through your shell or secret manager. Flyway applies the versioned migrations in `src/main/resources/db/migration` on startup. The entity classes under `com.tssc.backend.entity` declare table names with `@Table` and explicit field mappings with `@Column`; `BaseEntity` supplies the UUID string `id` mapping. Hibernate uses `ddl-auto=validate`, so Flyway owns table creation and Hibernate only checks the resulting schema. Automatic Hibernate schema changes are not enabled for production.

`application.properties` reads `CORS_ALLOWED_ORIGINS` from the backend process environment and defaults to the exact local origins `http://localhost:5173,http://127.0.0.1:5173`. Spring Boot does not load a plain `.env` file automatically; in IntelliJ, put the variable in the run configuration's **Environment variables** field or configure an EnvFile plugin to load the backend `.env`. The security CORS filter uses exact origins, allows credentialed requests and the required API methods/headers, and handles preflight before JWT authentication. Do not configure `*` with credentials enabled.

To verify table creation, connect to MySQL and run `USE tssc; SHOW TABLES;` and `SELECT version, description, success FROM flyway_schema_history;`. Tests use the test profile and in-memory H2; `application-test.properties` uses Hibernate `create-drop` only for that disposable test database, with Flyway disabled. The application profile uses Flyway and Hibernate `validate`.

## Run and test

```shell
mvn spring-boot:run
mvn test
mvn package
```

Tests use the test profile and in-memory H2. The running application uses MySQL.

## Important routes

- `POST /api/auth/login`, `/api/auth/refresh`, `/api/auth/logout`, `GET /api/auth/me`, `POST /api/auth/change-password`
- `POST /api/auth/provision-admin` — one-time secret-protected initial administrator
- Admin-only faculty account management at `/api/admin/faculty-accounts` (create, reset, activate/deactivate)
- Admin-only section credentials at `/api/admin/sections/access` (generate, reset, activate/deactivate)
- Admin institutional CRUD at `/api/admin/{institutions,departments,programs,sections,rooms,courses,section_courses,faculty,time_slots,constraints,substitution_eligibility}`
- `GET /api/admin/timetable/snapshot`, `POST /api/generate`
- Timetable versions at `/api/timetables` and admin create/publish endpoints under `/api/admin/timetables`
- Student passkey read-only access at `POST /api/sections/access`
- Faculty timetable and substitution routes under `/api/faculty` and `/api/substitutions`
- Admin substitution resolution at `POST /api/admin/substitutions/{id}/assignment`; Faculty lecture-specific availability at `GET /api/faculty/availability`
- Existing solver/helper/email routes remain available: `/api/generate`, `/api/substitutions/rank`, `/api/substitutions/resolve`, `/api/notifications/email`

See the repository [README](../README.md) for MySQL setup, first-admin provisioning, and dashboard steps for section credentials and faculty sign-ins. The student endpoint uses one shared section code/passkey; students do not need user rows. Only an administrator can create faculty login accounts from faculty master records. Faculty passwords and section passkeys are stored as BCrypt hashes. Faculty credentials are shared by the administrator directly and are never delivered through email.

Faculty account creation, reset and self-service password changes do not use SMTP. The separate email service remains available for unrelated notifications such as substitution messages.

Create an institution under **Institutional Data Tables → Institutions** before adding departments. The Department form requires selecting an existing institution; the backend rejects missing or unknown institution IDs.

Substitute matching uses P1 for faculty already teaching the section, P2 for faculty with an explicit course qualification, and P3 for other faculty explicitly approved for that course under **Substitute eligibility**. The additive Flyway migration creates this eligibility mapping; the Admin assignment endpoint rechecks current timetable conflicts and weekly load before recording an audited assignment.

## Optional campus demo seed

The SVVV-style campus dataset is an opt-in local development seed. It is disabled by default and only runs with the `dev` profile. Configure `APP_SEED_CAMPUS_DEMO_DATA=true` in the backend process environment (or the IntelliJ run configuration) together with `SPRING_PROFILES_ACTIVE=dev`, then start the backend. The runner prints a read-only count preview before inserting; exact existing natural-key matches are reused, and subsequent runs are idempotent.

The seed creates clearly marked fictional faculty, sections, rooms, shifts, and sample curriculum. Course identity rows sourced from published syllabus documents are marked `PARTIALLY_VERIFIED`; unsupported curriculum and all demo schedule requirements are marked `DEMO_ONLY`. Credits and official L-T-P/weekly-hour values are left unset when sources do not establish them. It does not create faculty login accounts or display/log section passkeys. The Admin dashboard shows persisted campus counts and course-verification counts; timetable generation is scoped to a selected institution, program, and semester.

## Temporary local Admin password reset

For local recovery only, a one-shot reset runner is available when both the `dev` profile and `APP_ADMIN_PASSWORD_RESET_ENABLED=true` are set. In IntelliJ, add those values plus `APP_ADMIN_PASSWORD_RESET_EMAIL` and `APP_ADMIN_PASSWORD_RESET_PASSWORD` to the backend run configuration's environment variables; set `APP_SEED_CAMPUS_DEMO_DATA=false` so no other runner can change data, and never place the password in program arguments or source code. The utility requires exactly one existing Admin, checks the selected account is enabled, enforces the same 12-128 character mixed-case/number/symbol policy as faculty password changes, updates that account only, increments its JWT auth version, and revokes its unrevoked refresh tokens. It is disabled by default and creates no account or API route.

After a successful run, remove the three `APP_ADMIN_PASSWORD_RESET_*` variables from the run configuration and set `APP_ADMIN_PASSWORD_RESET_ENABLED=false` (or remove it). Restart normally without the reset switch. Verify login using `POST /api/auth/login` with JSON fields `email` and `password`; the response contains an access token and user information. Do not paste credentials or returned tokens into logs, source control, or shared channels.
