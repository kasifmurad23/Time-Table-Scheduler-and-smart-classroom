# TS-SC â€” Architecture Plan

**Project:** Smart Classroom & Timetable Scheduler (TS-SC)
**Repo:** `MeerAzmaanAli/TS-SC`
**Version:** 1.0 (draft)
**Date:** 2026-10-17

This document describes the system architecture for TS-SC, a web platform that
automatically generates conflict-free class timetables and handles live
faculty substitution with push notifications.

---

## 1. Goals

1. Eliminate manual, spreadsheet-driven timetabling.
2. Generate complete, conflict-free timetables automatically from institutional data.
3. Give Admin, Faculty, and Student users role-appropriate views.
4. Handle day-of substitution requests automatically with a priority-based matching engine.
5. Surface *why* a configuration is infeasible instead of failing silently.

## 2. System context

```text
React + TypeScript frontend (localhost:5173)
        |                         |
        | Spring REST API              | HTTPS JSON (VITE_API_URL)
        v                         v
MySQL       Spring Boot API (localhost:8000)
Auth, backend role authorization, Realtime       Google OR-Tools Java CP-SAT (in process)
                          Substitution helpers + email dispatch
```

The React frontend keeps its existing Spring Boot/MySQL backend data flow. Timetable generation,
substitution ranking/resolution, and email dispatch use the Java REST API. The
CP-SAT solver runs inside the Spring Boot process; the application has no
Python solver runtime or solver URL.

## 3. Components

### 3.1 Frontend â€” React

- Single-page app (Vite + React + TypeScript recommended).
- Three role-based shells sharing one design system:
  - **Admin dashboard:** CRUD for rooms, courses, faculty, sections,
    qualifications, time-slot grid, elective slot-blocks; "Generate Timetable"
    action; Conflict Inspector; publish/unpublish.
  - **Faculty view:** read-only weekly schedule; "Request substitute" action;
    incoming substitution requests inbox (accept/reject).
  - **Student view:** read-only section timetable; substitution / free-lecture
    notifications inbox.
- Talks to Spring Boot/MySQL backend directly for CRUD (via backend role authorization) and to the
  Spring Boot API for generation and substitution helpers. Receives push notifications for substitution
  events.

### 3.2 Data & auth layer â€” Spring Boot/MySQL backend (PostgreSQL)

- Single source of truth for all entities, constraints, timetable versions,
  substitution requests, penalties, and notification records.
- **Spring Security authentication** for login (email/password for V1).
- **backend role authorization (backend role authorization)** enforces role scoping in the database itself,
  so Faculty/Student cannot read outside their scope even via direct API calls.
- **Realtime** (optional) for live updates of substitution request status.

### 3.3 Backend and solver â€” Spring Boot + Google OR-Tools CP-SAT

- Java 17+ Spring Boot REST service with Google OR-Tools Java CP-SAT running
  inside the backend process; no Python runtime or remote solver is involved.
- `POST /generate`: accepts a snapshot JSON of entities + constraints,
  returns timetable entries or an infeasibility report.
- `GET /health`: liveness probe.
- Stateless: all input comes in the request; all output is returned in the
  response and then persisted by the caller.

### 3.4 Substitution engine

Pure substitution ranking and resolution endpoints live in the Spring Boot
backend. Responsibilities:

1. On a faculty substitution request, compute candidate faculty in priority order:
   - **P1** â€” faculty already teaching that section AND free in the slot.
   - **P2** â€” faculty teaching the same course AND free in the slot.
   - **P3** â€” other faculty free in the slot.
2. Fan out the request to candidates (push notification + inbox entry).
3. Accept responses until the deadline (**10 minutes after the lecture starts**).
4. Resolve: highest compatibility wins (P1 > P2 > P3); tie-break inside one
   level by lowest current weekly load, then earliest response.
5. If nobody accepts by the deadline, mark the lecture free and notify students.
6. Record a **penalty** row for every candidate who rejects (or times out),
   visible to Admin for repeated-rejection review.

### 3.5 Push notifications

- Firebase Cloud Messaging (FCM) for Android/web push.
- A backend sender (Edge Function) dispatches on substitution events:
  request â†’ candidates, acceptance â†’ requester + students, no-acceptance â†’
  students ("lecture free").
- Device tokens stored per user in `device_tokens`.

## 4. Data model (core tables)

| Table | Purpose |
|---|---|
| `institutions` | Future multi-institution support (V1: single row) |
| `departments`, `programs` | Academic organisation |
| `sections` | Student groups sharing a timetable (program, semester, strength) |
| `rooms` | type, capacity, equipment tags |
| `courses` | credits, sessions/week, duration, lab-required flag |
| `faculty` | department, max weekly load |
| `faculty_qualifications` | many-to-many faculty â†” courses they may teach |
| `time_slots` | weekly grid (day, period, start/end) |
| `elective_slot_blocks` | slots reserved exclusively for electives |
| `constraints` | configurable hard/soft rules (not hardcoded) |
| `timetable_versions` | draft / published generations |
| `timetable_entries` | one row per scheduled session (version, slot, room, faculty, course, section) |
| `substitution_requests` | requester, lecture ref, deadline, status |
| `substitution_candidates` | per-candidate priority, response, responded_at |
| `substitution_penalties` | faculty, request ref, reason (rejected / timed-out), created_at |
| `device_tokens` | user â†” FCM token |
| `notifications` | inbox record of every push sent |

## 5. Timetable generation flow

1. Admin clicks **Generate Timetable**.
2. Frontend snapshots entities + constraints from Spring Boot/MySQL backend.
3. Snapshot POSTed to Spring Boot `/generate`.
4. Java CP-SAT builds Boolean assignment variables for session/time, session/room,
   and session/faculty combinations and enforces:
   - **Hard:** no double-booking of faculty/room/section per slot; room
     capacity & type fit; faculty qualified; faculty load â‰¤ max; elective
     sessions only in reserved blocks.
   - **Soft (weighted objective):** minimise gaps, spread sessions across days,
     balance faculty load.
5. On success: entries written to `timetable_entries` under a new **draft**
   `timetable_versions` row.
6. On infeasibility: solver returns the unsatisfiable constraint set; UI shows
   the specific cause (not a generic error).
7. Admin reviews soft-constraint violations in the **Conflict Inspector**,
   then publishes â†’ exactly one published version per section becomes visible
   to Faculty/Student.

## 6. Substitution flow (detailed)

```
Faculty raises request
        â”‚
        â–¼
Compute candidates (P1 â†’ P2 â†’ P3), all free in the slot
        â”‚
        â–¼
Fan-out: push + inbox to candidates (deadline = lecture_start + 10 min)
        â”‚
        â”œâ”€â”€ accept(s) â”€â”€â–º pick highest priority (tie: lowest load, then earliest)
        â”‚                      â”œâ”€â”€ notify requester + students of substitute
        â”‚                      â””â”€â”€ record penalties for rejecters
        â”‚
        â””â”€â”€ none â”€â”€â–º mark lecture free â”€â”€â–º notify students "lecture free"
```

- Penalty rows accumulate per faculty; Admin dashboard shows a
  repeated-rejection report.
- All state transitions are idempotent so retries and double-taps are safe.

## 7. Auth & authorization

- Spring Security authentication (email/password). A `profiles` table maps `users.id â†’
  role` (`admin` | `faculty` | `student`) plus `faculty_id` / `section_id` links.
- backend role authorization policies:
  - Admin: full read/write.
  - Faculty: read own `timetable_entries` (via published versions), read/write
    own substitution requests and candidate responses.
  - Student: read own section's published timetable + own notifications.
- Service-role key used **only** server-side (server-side operations only).

## 8. API contracts

### Spring Boot API

- `POST /generate` â€” body: the snapshot contract in `frontend/src/lib/timetable.ts`;
  response: `{ status, entries, violations, causes }`.
- `GET /health` â€” `{ "status": "ok" }`.
- `POST /substitutions/rank`, `/substitutions/resolve`, and
  `/notifications/email` retain the current frontend contracts.

### Substitution API (Spring Boot)

- `POST /substitutions` â€” create request (faculty).
- `POST /substitutions/{id}/respond` â€” accept/reject (candidate faculty).
- `GET /substitutions/inbox` â€” candidate's pending requests.
- Push delivery is a side effect of each transition.

## 9. Deployment

| Piece | Target (V1) |
|---|---|
| Frontend | Vercel (static) |
| Spring Boot/MySQL backend | Hosted (Postgres + Auth + Edge Functions) |
| Backend + solver | Java 17 Spring Boot service (Dockerfile in `backend/`) |
| Push | Firebase Cloud Messaging |

No specialised hardware; CP-SAT solves institution-scale instances in
seconds to a few minutes on commodity compute.

## 10. Non-functional notes

- **Performance:** generation in minutes for hundreds of sessions; CRUD and
  dashboards < 2 s.
- **Reliability:** generation failures always explain themselves; substitution
  resolution is idempotent.
- **Security:** HTTPS everywhere; backend role authorization as the authorization backstop; service
  keys never shipped to the client.
- **Maintainability:** constraints stored as data rows, not code branches.
- **Extensibility:** institution-level foreign keys throughout for future
  multi-tenancy.

## 11. Open decisions

1. The Spring Boot API provides stateless ranking/resolution helpers; Spring Boot/MySQL backend
   stores requests, responses, and penalties.
2. Web push vs. native app shell for FCM on mobile (V1: web push).
3. Tie-break rule inside one priority level (proposed: lowest weekly load, then earliest response).

