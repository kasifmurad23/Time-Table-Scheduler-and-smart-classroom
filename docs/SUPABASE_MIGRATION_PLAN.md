# Supabase migration inventory and plan

## Frontend call-site inventory

| Frontend area | Supabase operations and expected data | Spring API mapping |
|---|---|---|
| `lib/auth.tsx`, `pages/Login.tsx` | `auth.getSession`, `onAuthStateChange`, email/password sign-in, profile role lookup, sign-out; student `get_section_timetable(code, passkey)` returns `{success,error?,section,has_published_timetable,entries,today_substitutions}` | `/api/auth/login`, `/me`, `/logout`, `/refresh`; `/api/sections/access` with the same timetable envelope |
| `components/EntityTable.tsx`, `EntityForm.tsx` | List/filter institutional rows, resolve reference labels, read/write faculty qualifications and CRUD departments/programs/sections/rooms/courses/section_courses/faculty/time_slots/constraints | Typed admin CRUD under `/api/admin/{institutions,departments,programs,sections,rooms,courses,section-courses,faculty,time-slots,constraints}`; qualification associations use faculty DTOs |
| `lib/timetable.ts` | Snapshot reads institutions, sections (strength/batch_count), courses, section_courses, faculty loads, rooms, ordered time slots, qualifications, elective blocks, JSON constraints | `/api/admin/timetable/snapshot` (admin only), request/response remains solver snake_case |
| `pages/admin/GeneratePage.tsx` | Create timetable version and batch entries; preserve entries' section/course/faculty/room/time_slot ids, elective and batch | `/api/admin/timetables` create draft and `/api/admin/timetables/{id}/entries` transaction |
| `components/TimetablePreview.tsx`, `pages/admin/InspectPage.tsx` | Version list/status/details, entries, section/faculty/slot labels, publish/archive/update status | `/api/timetables`, `/api/timetables/{id}`, `/api/admin/timetables/{id}/publish`, `/archive`; faculty sees only published versions |
| `pages/StudentView.tsx` | Validate stored section code/passkey and fetch published entries plus today's substitutions; renew credentials | Read-only `/api/sections/access`, passkey hash comparison; existing section-access UX preserved |
| `pages/FacultyView.tsx`, `lib/substitution.ts`, `components/SubstitutionInbox.tsx` | Published faculty timetable; own requests and covering requests; candidate lists/responses; ranking, resolve, status updates, penalties, email alerts | `/api/faculty/timetable`, `/api/substitutions` create/list/respond/resolve; existing `/api/substitutions/rank`, `/resolve`, `/api/notifications/email` contracts retained |
| `pages/AdminDashboard.tsx`, `pages/admin/PenaltiesPage.tsx` | Six entity counts, all substitution requests, clear substitution data, penalties | `/api/admin/dashboard`, `/api/admin/substitutions`, `/api/admin/substitutions/clear`, `/api/admin/penalties` |
| `components/SectionPasskeyManager.tsx` | List/set section passkey and code | `/api/admin/sections` DTO never returns passkey hash |
| Notifications/device tokens | Tables exist in schema; no current frontend `.from()` call sites | `/api/notifications` and optional device-token endpoints, ownership scoped |

There are no Supabase Storage or Realtime call sites. The student passkey is currently saved in browser local storage by the existing workflow; migrate access calls to the backend and avoid logging or returning it. Auth tokens must not use local storage.

## Existing migration source of truth

Supabase migrations `0001` through `0012` define institutions, departments, programs, sections, rooms, courses, faculty, qualification and section-course joins, time slots, elective blocks, scheduling constraints, timetable versions and entries, substitution requests/candidates/penalties, profiles, notifications and device tokens. Later migrations add `batch_count`, entry `batch`, course `is_elective`, version `violations`, section `code`/passkey and SQL functions/triggers for section access and substitution resolution. PostgreSQL RLS/functions/triggers are not portable; their authorization and business rules belong in Spring services.

## Existing backend contracts

`ApiController` currently exposes health, `POST /api/generate`, `POST /api/substitutions/rank`, `POST /api/substitutions/resolve`, and `POST /api/notifications/email` (also legacy unprefixed aliases). The solver request and result use snake_case DTOs in `ApiDtos`; preserve these payloads. `TimetableSolver` and `EmailService` remain backend-owned and are not rewritten.

## Persistence and relationship plan

Use UUID string IDs consistently. Foreign keys mirror the migration graph: institution → departments/rooms/faculty/time slots/constraints/versions; department → programs/courses/faculty; program → sections; section ↔ course via `section_courses`; faculty ↔ course via qualifications; timetable version → entries; entries → section/course/faculty/room/slot; substitution request → entry/requester/assignee; candidate → request/faculty; penalty → faculty/request; user → optional faculty/section; notifications/device tokens → user; refresh token → user. Use JSON columns for constraint values and violations, `TIME` for slot times, `DATETIME(6)` for instants, and hashed values for credentials/passkeys.

