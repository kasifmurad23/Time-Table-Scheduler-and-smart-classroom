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

Copy `.env.example` as a reference, then supply values through your shell or secret manager. Flyway applies the MySQL schema migrations on startup; Hibernate validates the schema and does not create or reset production data.

## Run and test

```shell
mvn spring-boot:run
mvn test
mvn package
```

Tests use the test profile and in-memory H2. The running application uses MySQL.

## Important routes

- `POST /api/auth/login`, `/api/auth/register` (administrator only), `/api/auth/refresh`, `/api/auth/logout`, `GET /api/auth/me`
- `POST /api/auth/provision-admin` — one-time secret-protected initial administrator
- Admin institutional CRUD at `/api/admin/{institutions,departments,programs,sections,rooms,courses,section_courses,faculty,time_slots,constraints}`
- `GET /api/admin/timetable/snapshot`, `POST /api/generate`
- Timetable versions at `/api/timetables` and admin create/publish endpoints under `/api/admin/timetables`
- Student passkey read-only access at `POST /api/sections/access`
- Faculty timetable and substitution routes under `/api/faculty` and `/api/substitutions`
- Existing solver/helper/email routes remain available: `/api/generate`, `/api/substitutions/rank`, `/api/substitutions/resolve`, `/api/notifications/email`

See the repository [README](../README.md) for MySQL setup and first-admin provisioning.
