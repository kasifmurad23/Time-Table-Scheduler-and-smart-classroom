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

Create a MySQL database and application user. Copy the backend values from `.env.example` into the backend process environment; Flyway creates the schema at startup. Keep database credentials, JWT secrets, SMTP credentials, and the admin provisioning secret in the backend environment only.

Generate a JWT signing key with `openssl rand -base64 48`. Use a long, random `ADMIN_PROVISION_SECRET`. For local HTTP development set `AUTH_COOKIE_SECURE=false`; production must use HTTPS and `AUTH_COOKIE_SECURE=true`.

### Windows PowerShell

Terminal 1, with backend environment variables set:

```powershell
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

There is no public administrator registration. After starting the backend with `ADMIN_PROVISION_SECRET`, provision the first administrator once:

```powershell
$body = @{ email = 'admin@example.edu'; password = 'use-a-unique-password-at-least-12-chars' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8000/api/auth/provision-admin -Headers @{ 'X-Provision-Secret' = $env:ADMIN_PROVISION_SECRET } -ContentType 'application/json' -Body $body
```

The endpoint refuses provisioning after an administrator already exists. It stores a BCrypt hash. Authenticated administrators can create faculty/student/admin accounts with `POST /api/auth/register`. The refresh token is HttpOnly and Secure in production; access tokens stay in frontend memory and expire after ten minutes by default.

## Email

Without `SMTP_HOST`, the existing email service logs a development dispatch. Set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, `SMTP_AUTH`, `SMTP_STARTTLS`, and `FROM_EMAIL` in the backend environment to send real email.

## Verification

```bash
cd backend && mvn test
cd ../frontend && npm run build
```

For production, set `VITE_API_URL` to the backend origin and `CORS_ALLOWED_ORIGINS` to the frontend origin. Keep `AUTH_COOKIE_SECURE=true` and use HTTPS.
