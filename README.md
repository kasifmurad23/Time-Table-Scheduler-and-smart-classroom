# TS-SC — Smart Classroom & Timetable Scheduler

React + TypeScript frontend and a Spring Boot REST backend with MySQL persistence, Spring Data JPA, Flyway migrations, BCrypt/JWT authentication, the in-process Google OR-Tools CP-SAT timetable solver, substitution workflows, and email notifications.

## Repository layout

| Directory | Contents |
|---|---|
| `frontend/` | React + TypeScript + Vite application |
| `backend/` | Spring Boot API, MySQL/JPA services, and OR-Tools solver |
| `docs/` | Architecture, product, and migration documentation |

## Requirements

- Java 17 or newer and Maven 3.9+
- Node.js and npm
- MySQL 8.0+

## Configure and run locally

Create a local MySQL database and application user. For example, run these statements in the MySQL client as a database administrator (replace the sample password):

```sql
CREATE DATABASE tssc CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'tssc'@'localhost' IDENTIFIED BY 'replace-with-a-local-db-password';
GRANT ALL PRIVILEGES ON tssc.* TO 'tssc'@'localhost';
```

The backend connects with `DB_URL`, `DB_USER`, and `DB_PASSWORD`. For a local MySQL server, use `jdbc:mysql://localhost:3306/tssc?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`, user `tssc`, and the password you chose above. The defaults in `application.properties` use the same database name, but explicitly setting these values avoids environment-dependent connection settings. Keep database credentials, JWT secrets, SMTP credentials, and the admin provisioning secret in the backend environment only.

Flyway applies `backend/src/main/resources/db/migration/V1__application_schema.sql` at startup. The entity `@Table` mappings name the application tables: `institutions`, `departments`, `programs`, `sections`, `rooms`, `courses`, `faculty`, `faculty_qualifications`, `section_courses`, `time_slots`, `elective_slot_blocks`, `scheduling_constraints`, `timetable_versions`, `timetable_entries`, `substitution_requests`, `substitution_candidates`, `substitution_penalties`, `users`, `notifications`, `device_tokens`, and `refresh_tokens`. Column mappings are declared on the entity fields with `@Column`; `BaseEntity` provides the UUID string `id` column for entities that extend it. Hibernate is configured with `spring.jpa.hibernate.ddl-auto=validate`: it checks Flyway's schema and does not create, update, or reset tables. Do not change this to an automatic schema-update mode for production.

After the backend starts, check the schema and table list in MySQL:

```sql
USE tssc;
SHOW TABLES;
SELECT version, description, success FROM flyway_schema_history;
```

### Create your first institution and department

Sign in as an administrator and open **Institutional Data Tables → Institutions**. Select **Add Institution**, enter its name, and save. The new institution appears in the institution table. Next open **Departments → Add Department**, choose the saved institution in the Institution dropdown, enter the department name, and save. The department API requires a real institution ID; it does not fill in a fake or implicit one.

Generate a JWT signing key with `openssl rand -base64 48`. Use a long, random `ADMIN_PROVISION_SECRET`. For local HTTP development set `AUTH_COOKIE_SECURE=false`; production must use HTTPS and `AUTH_COOKIE_SECURE=true`.

### Windows PowerShell

Terminal 1, with backend environment variables set:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/tssc?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:DB_USER = 'tssc'
$env:DB_PASSWORD = 'replace-with-a-local-db-password'
$env:AUTH_COOKIE_SECURE = 'false'
$env:JWT_SECRET = (openssl rand -base64 48)
$env:ADMIN_PROVISION_SECRET = ([guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N'))
cd backend
mvn spring-boot:run
```

Terminal 2:

```powershell
cd frontend
npm ci
Copy-Item .env.example .env
npm run dev
```

`frontend/.env.example` contains only `VITE_API_URL`. The default backend URL is `http://localhost:8000`; Vite runs at `http://localhost:5173`.

### macOS / Linux

```bash
cd backend && mvn spring-boot:run
```

In another terminal:

```bash
cd frontend && npm ci
cp .env.example .env
npm run dev
```

Set backend variables in the shell or deployment secret manager before starting Spring Boot. Health check: `GET http://localhost:8000/health`.

## First administrator

There is no public administrator registration. After starting the backend with `ADMIN_PROVISION_SECRET`, provision the first administrator once. Choose the email and password yourself; use a unique password of at least 12 characters and do not put it in source files or commit it:

```powershell
$adminEmail = Read-Host 'Choose the first administrator email'
$adminPassword = Read-Host 'Choose a unique administrator password (12 or more characters)'
$body = @{ email = $adminEmail; password = $adminPassword } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8000/api/auth/provision-admin -Headers @{ 'X-Provision-Secret' = $env:ADMIN_PROVISION_SECRET } -ContentType 'application/json' -Body $body
```

The endpoint refuses provisioning after an administrator already exists. It stores a BCrypt hash. Go to the frontend's Administrative access form and log in using the email/password you just selected.

### Create student section access

In the admin dashboard, create each section under **Institutional Data Tables → Sections** with its program, semester, strength, and section name. Then use **Section Access & Passkey Manager** to generate credentials. Section codes are generated from department, year, and section where possible; passkeys are cryptographically random and only displayed immediately after issue/reset. Use **Copy Info** before leaving the page. Only the BCrypt hash is stored. Students in the same section share these credentials and use **Student Access**; there are no individual student accounts. A published timetable is required for schedule entries to appear.

### Create faculty sign-in

Create the faculty member's master record first under **Institutional Data Tables → Faculty**, including their login email and department. Under **Faculty User Authentication Manager**, find the existing record and choose **Create Login**. Admin enters or securely generates a password, then receives the credentials once to copy and share personally; the backend stores only a BCrypt hash and does not send faculty credentials by email. Faculty accounts are immediately usable. Admin can reset an existing account without creating a duplicate, and the reset invalidates existing sessions. Faculty can later change their password from **Password & Security** in their dashboard. Faculty self-registration is not supported.

Administrators choose **Administrative access** and use their provisioned email/password. Faculty and administrators authenticate through `POST /api/auth/login`; the backend role decides the allowed routes. Student section access calls `POST /api/sections/access`. The refresh token is HttpOnly and Secure in production; access tokens stay in frontend memory and expire after ten minutes by default.

## Email

Faculty account creation, password reset and self-service password change do not require SMTP and do not send credentials or password-change notifications by email. The entered/generated password is held temporarily in the Admin page memory for the one-time confirmation view and is cleared when that dialog closes. Other application email features, such as substitution notifications, remain separate.

## Verification

```bash
cd backend && mvn test
cd ../frontend && npm run build
```

For production, set `VITE_API_URL` to the backend origin and `CORS_ALLOWED_ORIGINS` to the frontend origin. Keep `AUTH_COOKIE_SECURE=true` and use HTTPS.
