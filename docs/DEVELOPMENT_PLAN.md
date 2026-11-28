# TS-SC â€” Development Plan

**Project:** Smart Classroom & Timetable Scheduler (TS-SC)
**Repo:** `MeerAzmaanAli/TS-SC`
**Timeline:** Julâ€“Dec 2026 (B.Tech major project, SVVV Indore)
**Team:** Meer Azmaan Ali, Harsh Mehadele, Kasif Murad, Pushkar Kumawat
**Guide:** Prof. Akash Kanugo

This plan breaks the build into phases with concrete milestones. Each phase
ends with something demoable. See `ARCHITECTURE.md` for the system design.

**Working conventions**

- `main` is always deployable. Feature work happens on short-lived branches,
  merged via pull request with one reviewer.
- Commit messages: `<area>: <what changed>` (e.g. `solver: add room capacity constraint`).
- Every phase ends with its acceptance criteria checked off before moving on.

---

## Phase 0 â€” Repo setup & foundations (Week 1)

- [x] Architecture plan and development plan in `docs/`
- [x] Monorepo layout: `frontend/`, `backend/`, `supabase/` (migrations, seed)
- [ ] Tooling: Node + npm, Java 17 + Maven, pre-commit (lint/format)
- [ ] `.env.example` files for every component (no secrets committed)

**Done when:** fresh clone â†’ documented setup steps â†’ each component boots
"hello world".

## Phase 1 â€” Data layer (Weeks 2â€“3)

- [ ] Spring Boot/MySQL backend schema migration for all tables in `ARCHITECTURE.md` Â§4
      (institutions â†’ notifications), with foreign keys and indexes
- [ ] backend role authorization policies for `admin` / `faculty` / `student` (see Â§7)
- [ ] `profiles` table linking `auth.users` to roles (+ faculty/section links)
- [ ] Seed script with realistic demo data (2 departments, ~10 faculty,
      ~8 rooms, ~12 courses, 4 sections, full slot grid)
- [ ] Document the ER diagram in `docs/`

**Done when:** seed runs cleanly; a faculty login sees only its own rows;
a student login sees only its section.

## Phase 2 â€” Admin entity management (Weeks 4â€“5)

- [ ] Admin dashboard shell + navigation
- [ ] CRUD screens: rooms, courses, faculty, sections, qualifications,
      time-slot grid, elective slot-blocks, constraints
- [ ] Form validation with clear inline errors; safe-delete (block when
      referenced, listing dependents) per REQ-1â€¦REQ-6

**Done when:** an admin can enter the full demo dataset through the UI alone.

## Phase 3 â€” Java backend and CP-SAT solver (Weeks 6â€“8)

- [x] Spring Boot service: `POST /generate`, `GET /health`, Docker image
- [x] Snapshot loader: entities + constraints JSON â†’ solver model
- [x] Java CP-SAT decision variables for each session's slot, room, and faculty assignment
- [x] Hard constraints (REQ-9): no double-booking; capacity/type fit;
      qualification; load â‰¤ max; electives only in reserved blocks
- [x] Soft constraints as weighted objective (REQ-10): gaps, day spread,
      load balance
- [x] Infeasibility reporting: return the relaxed constraint group(s)
      (REQ-11), surfaced by the UI

**Done when:** demo dataset generates a conflict-free timetable in under
2 minutes; an over-constrained input returns a named cause.

## Phase 4 â€” Generation, review & publish (Weeks 9â€“10)

- [ ] "Generate Timetable" action â†’ snapshot â†’ solver â†’ draft
      `timetable_versions` + `timetable_entries`
- [ ] Conflict Inspector: list soft-constraint violations per draft (REQ-14)
- [ ] Publish / unpublish; exactly one published version per section (REQ-15, REQ-16)
- [ ] Faculty & Student read-only weekly views (REQ-19, REQ-20)

**Done when:** end-to-end demo: data in â†’ generate â†’ inspect â†’ publish â†’
faculty/student see their schedules.

## Phase 5 â€” Substitution engine with Faculty Email Notifications (Weeks 11â€“13)

- [x] Tables: substitution_requests, substitution_candidates, substitution_penalties
- [x] Candidate computation: P1 (section faculty, free) -> P2 (same course, free) -> P3 (other faculty, free)
- [x] Fan-out + email notification dispatch to candidates; deadline = lecture start + 10 min
- [x] Resolution: highest priority wins; tie-break = lowest weekly load, then earliest response
- [x] Winner and requester email delivery on assignment confirmation
- [x] No-acceptance path: lecture marked unfilled, requester notified via email (student push on hold)
- [x] Penalty recording on reject/timeout + Admin repeat-offender report
- [x] Faculty Request substitute UI + candidate inbox (accept/reject)
      `substitution_penalties`
- [ ] Candidate computation: P1 (section's faculty, free) â†’ P2 (same course,
      free) â†’ P3 (other faculty, free)
- [ ] Fan-out + inbox; deadline = lecture start + 10 min
- [ ] Resolution: highest priority wins; tie-break = lowest weekly load,
      then earliest response
- [ ] No-acceptance path: lecture marked free, students notified
- [ ] Penalty recording on reject/timeout + Admin repeat-offender report
- [ ] Faculty "Request substitute" UI + candidate inbox (accept/reject)

**Done when:** scripted drill â€” request â†’ two accepts â†’ P1 wins; request â†’
silence â†’ students see "lecture free"; penalties visible to admin.

## Phase 6 â€” Push notifications (Week 14)

- [ ] Firebase project + FCM integration; `device_tokens` table
- [ ] Backend sender on substitution events (request, assigned, lecture free)
- [ ] Student/faculty notification inbox in the app
- [ ] Permission/registration flow on first login

**Done when:** substitution drill delivers real push notifications to
enrolled test devices.

## Phase 7 â€” Hardening & submission (Weeks 15â€“16)

- [x] Load test with a larger synthetic dataset; record timings
- [ ] backend role authorization penetration check (attempt cross-role reads via API)
- [ ] Admin User Guide PDF; in-app tooltips pass
- [ ] README, demo video script, final report figures
- [ ] Code freeze â†’ tag `v1.0`

**Done when:** checklist above is green and the guide PDF is in the repo.

---

## Suggested task split (4 members)

| Member | Primary ownership |
|---|---|
| Meer Azmaan Ali | Solver microservice (Phase 3), generation flow |
| Harsh Mehadele | Spring Boot/MySQL backend schema + backend role authorization + seed (Phase 1) |
| Kasif Murad | React frontend: admin + role views (Phases 2, 4) |
| Pushkar Kumawat | Substitution engine + push (Phases 5â€“6) |

Everyone reviews everyone else's PRs; Phase 7 is all hands.

## Risks

| Risk | Mitigation |
|---|---|
| Solver too slow on real data | Start Phase 3 early; keep a smaller "demo mode" dataset |
| backend role authorization misconfiguration leaks data | Phase 7 penetration check is mandatory, not optional |
| FCM setup delays | Begin Firebase project in Phase 5 in parallel |
| Scope creep (new features) | Freeze scope after Phase 4; new ideas go to a v2 backlog |

## Definition of done (project)

- [ ] Working platform: data in â†’ conflict-free timetable out â†’ role views
- [ ] Substitution flow with priorities, deadline, penalties, push notifications
- [ ] Conflict Inspector + infeasibility explanations
- [ ] Admin User Guide PDF
- [ ] Tagged `v1.0` in `MeerAzmaanAli/TS-SC`

