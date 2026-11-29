package com.tssc.backend.service;

import com.tssc.backend.dto.request.SendEmailRequest;
import com.tssc.backend.dto.response.AdminSubstitutionResponse;
import com.tssc.backend.dto.response.CandidateResponseResult;
import com.tssc.backend.dto.response.CoveringSubstitutionResponse;
import com.tssc.backend.dto.response.FacultyAvailabilityResponse;
import com.tssc.backend.dto.response.MySubstitutionResponse;
import com.tssc.backend.dto.response.SubstitutionCandidateResponse;
import com.tssc.backend.dto.response.SubstitutionCreateResponse;
import com.tssc.backend.dto.response.SubstitutionInboxResponse;
import com.tssc.backend.dto.response.SubstitutionPenaltyResponse;
import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
public class SubstitutionService {
    private final SubstitutionRequestRepository requests;
    private final SubstitutionCandidateRepository candidates;
    private final SubstitutionPenaltyRepository penalties;
    private final TimetableVersionRepository versions;
    private final TimetableEntryRepository entries;
    private final FacultyQualificationRepository qualifications;
    private final FacultySubstitutionEligibilityRepository substitutionEligibility;
    private final FacultyRepository faculty;
    private final CourseRepository courses;
    private final SectionRepository sections;
    private final RoomRepository rooms;
    private final TimeSlotRepository slots;
    private final DepartmentRepository departments;
    private final EmailService email;

    public SubstitutionService(SubstitutionRequestRepository sr, SubstitutionCandidateRepository sc, SubstitutionPenaltyRepository sp, TimetableVersionRepository tv, TimetableEntryRepository te, FacultyQualificationRepository q, FacultySubstitutionEligibilityRepository substitutionEligibility, FacultyRepository f, CourseRepository c, SectionRepository s, RoomRepository r, TimeSlotRepository ts, DepartmentRepository departments, EmailService email) {
        requests = sr;
        candidates = sc;
        penalties = sp;
        versions = tv;
        entries = te;
        qualifications = q;
        this.substitutionEligibility = substitutionEligibility;
        faculty = f;
        courses = c;
        sections = s;
        rooms = r;
        slots = ts;
        this.departments = departments;
        this.email = email;
    }

    @Transactional
    public SubstitutionCreateResponse create(String requesterId, String entryId, LocalDate lectureDate, String reason) {
        TimetableVersionEntity version = publishedVersion();
        TimetableEntryEntity target = publishedEntry(entryId, version);
        if (!requesterId.equals(target.getFacultyId()))
            throw new org.springframework.security.access.AccessDeniedException("You can only request substitution for your own class.");
        TimeSlotEntity slot = slots.findById(target.getTimeSlotId()).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lectureStartsAt = validateLectureDate(lectureDate, slot, now);
        boolean alreadyActive = requests.findByTimetableEntryId(entryId).stream()
                .anyMatch(existing -> lectureDate.equals(existing.getLectureDate())
                        && ("open".equals(existing.getStatus()) || "assigned".equals(existing.getStatus())
                        || ("unfilled".equals(existing.getStatus()) && existing.isAdminInterventionRequired())));
        if (alreadyActive)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A substitution request is already active for this lecture.");
        List<RankedFaculty> ranked = rankCandidates(version, target, requesterId, lectureDate);
        if (ranked.isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No eligible faculty are available for this lecture. Check course qualifications and timetable availability.");

        SubstitutionRequestEntity req = new SubstitutionRequestEntity();
        req.setInstitutionId(version.getInstitutionId());
        req.setRequesterFacultyId(requesterId);
        req.setTimetableEntryId(entryId);
        req.setLectureDate(lectureDate);
        req.setReason(reason);
        req.setDeadline(now.plusHours(2).isBefore(lectureStartsAt) ? now.plusHours(2) : lectureStartsAt);
        req.setStatus("open");
        req.setCreatedAt(now);
        requests.save(req);
        FacultyEntity requester = faculty.findById(requesterId).orElseThrow();
        CourseEntity course = courses.findById(target.getCourseId()).orElseThrow();
        String courseLabel = course.getCode() + " - " + course.getName();
        for (RankedFaculty candidate : ranked) {
            FacultyEntity f = candidate.faculty();
            SubstitutionCandidateEntity c = new SubstitutionCandidateEntity();
            c.setRequestId(req.getId());
            c.setFacultyId(f.getId());
            c.setPriority(candidate.priority());
            c.setResponse("pending");
            candidates.save(c);
            String body = "<p>" + requester.getName() + " requested coverage for " + courseLabel + " at period " + slot.getPeriod() + ". Please respond in the TS-SC faculty portal before " + req.getDeadline() + ".</p>";
            email.send(new SendEmailRequest(f.getEmail(), f.getName(), "[TS-SC] Substitution request for " + courseLabel, body, null));
        }
        return new SubstitutionCreateResponse(req.getId(), req.getStatus(), req.getDeadline());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CandidateResponseResult respond(String facultyId, String requestId, String response) {
        SubstitutionRequestEntity req = lockedRequest(requestId);
        if (!"open".equals(req.getStatus())) throw new IllegalStateException("This request is no longer open.");
        SubstitutionCandidateEntity cand = candidates.findByRequestIdAndFacultyId(requestId, facultyId).orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("You are not a candidate for this request."));
        if (!"pending".equals(cand.getResponse())) throw new IllegalStateException("You have already responded.");
        LocalDateTime now = LocalDateTime.now();
        if (!req.getDeadline().isAfter(now)) {
            finalize(req);
            return new CandidateResponseResult("pending_admin", "timed_out");
        }
        cand.setResponse(response);
        cand.setRespondedAt(now);
        candidates.save(cand);
        List<SubstitutionCandidateEntity> rows = candidates.findByRequestId(requestId);
        if (rows.stream().noneMatch(row -> "pending".equals(row.getResponse()))) resolveIfReady(requestId);
        return new CandidateResponseResult(publicStatus(req), response);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean resolveIfReady(String id) {
        SubstitutionRequestEntity req = lockedRequest(id);
        if (!"open".equals(req.getStatus())) return false;
        List<SubstitutionCandidateEntity> rows = candidates.findByRequestId(id);
        LocalDateTime now = LocalDateTime.now();
        boolean expired = !req.getDeadline().isAfter(now);
        if (!expired && rows.stream().anyMatch(row -> "pending".equals(row.getResponse()))) return false;
        if (!expired && rows.stream().noneMatch(row -> "accepted".equals(row.getResponse()))) return false;
        if (expired) {
            for (SubstitutionCandidateEntity row : rows) {
                if ("pending".equals(row.getResponse())) {
                    row.setResponse("timed_out");
                    row.setRespondedAt(now);
                    candidates.save(row);
                }
            }
        }
        List<SubstitutionCandidateEntity> accepted = rows.stream()
                .filter(row -> "accepted".equals(row.getResponse()))
                .sorted(Comparator.comparingInt(SubstitutionCandidateEntity::getPriority)
                        .thenComparing(row -> row.getRespondedAt() == null ? LocalDateTime.MAX : row.getRespondedAt())
                        .thenComparing(SubstitutionCandidateEntity::getFacultyId))
                .toList();
        for (SubstitutionCandidateEntity candidate : accepted) {
            if (assignIfCurrentlyEligible(req, candidate.getFacultyId(), null, "faculty_acceptance")) return true;
        }
        finalize(req);
        return true;
    }

    @Transactional
    public boolean resolveIfInvolved(String facultyId, String id) {
        SubstitutionRequestEntity req = requests.findById(id).orElseThrow(() -> new NoSuchElementException("Substitution request not found"));
        boolean allowed = facultyId.equals(req.getRequesterFacultyId()) || candidates.findByRequestIdAndFacultyId(id, facultyId).isPresent() || facultyId.equals(req.getAssignedFacultyId());
        if (!allowed)
            throw new org.springframework.security.access.AccessDeniedException("You are not involved in this substitution request.");
        return resolveIfReady(id);
    }

    @Transactional
    public int sweep() {
        int count = 0;
        for (SubstitutionRequestEntity r : requests.findByStatus("open")) if (resolveIfReady(r.getId())) count++;
        return count;
    }

    private void finalize(SubstitutionRequestEntity r) {
        List<SubstitutionCandidateEntity> rows = candidates.findByRequestId(r.getId());
        LocalDateTime now = LocalDateTime.now();
        for (SubstitutionCandidateEntity c : rows) {
            String reason = c.getResponse();
            if ("pending".equals(reason)) {
                reason = "timed_out";
                c.setResponse(reason);
                candidates.save(c);
            }
            if ("rejected".equals(reason) || "timed_out".equals(reason)) {
                SubstitutionPenaltyEntity p = new SubstitutionPenaltyEntity();
                p.setInstitutionId(r.getInstitutionId());
                p.setFacultyId(c.getFacultyId());
                p.setRequestId(r.getId());
                p.setReason(reason);
                p.setCreatedAt(now);
                penalties.save(p);
            }
        }
        r.setStatus("unfilled");
        r.setAdminInterventionRequired(true);
        requests.save(r);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SubstitutionCreateResponse forceAssign(String requestId, String facultyId, String adminUserId) {
        SubstitutionRequestEntity request = lockedRequest(requestId);
        if (!"unfilled".equals(request.getStatus()) || !request.isAdminInterventionRequired()
                || request.getDeadline().isAfter(LocalDateTime.now()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This request is not awaiting Admin assignment.");
        if (request.getLectureDate() == null)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This legacy request has no lecture date and cannot be force-assigned safely.");
        if (!assignIfCurrentlyEligible(request, facultyId, adminUserId, "admin_force"))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The selected faculty member is no longer eligible or available for this lecture.");
        return new SubstitutionCreateResponse(request.getId(), publicStatus(request), request.getDeadline());
    }

    @Transactional(readOnly = true)
    public List<FacultyAvailabilityResponse> availableCandidates(String requesterId, String entryId, LocalDate lectureDate) {
        TimetableVersionEntity version = publishedVersion();
        TimetableEntryEntity target = publishedEntry(entryId, version);
        if (!Objects.equals(requesterId, target.getFacultyId()))
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only view eligible candidates for your own scheduled lecture.");
        TimeSlotEntity slot = slots.findById(target.getTimeSlotId()).orElseThrow();
        validateLectureDate(lectureDate, slot, LocalDateTime.now());
        return rankCandidates(version, target, requesterId, lectureDate).stream()
                .map(candidate -> {
                    String departmentName = Optional.ofNullable(candidate.faculty().getDepartmentId())
                            .flatMap(departments::findById).map(DepartmentEntity::getName)
                            .orElse("Unassigned department");
                    return new FacultyAvailabilityResponse(candidate.faculty().getId(),
                            candidate.faculty().getName(), departmentName,
                            candidate.priority(), candidate.weeklyLoad());
                })
                .toList();
    }

    private TimetableVersionEntity publishedVersion() {
        return versions.findByStatusOrderByCreatedAtDesc("published").stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "No published timetable is available."));
    }

    private TimetableEntryEntity publishedEntry(String entryId, TimetableVersionEntity version) {
        TimetableEntryEntity target = entries.findById(entryId)
                .orElseThrow(() -> new NoSuchElementException("Timetable entry not found"));
        if (!version.getId().equals(target.getVersionId()))
            throw new NoSuchElementException("Timetable entry not found");
        return target;
    }

    private LocalDateTime validateLectureDate(LocalDate lectureDate, TimeSlotEntity slot, LocalDateTime now) {
        if (lectureDate == null || lectureDate.getDayOfWeek().getValue() != slot.getDayOfWeek())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected date does not match this lecture's scheduled weekday.");
        LocalDateTime startsAt = LocalDateTime.of(lectureDate, slot.getStartsAt());
        if (!startsAt.isAfter(now))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The lecture has already started or passed. Select an upcoming occurrence.");
        return startsAt;
    }

    private List<RankedFaculty> rankCandidates(TimetableVersionEntity version, TimetableEntryEntity target,
                                               String requesterId, LocalDate lectureDate) {
        List<TimetableEntryEntity> scheduledEntries = entries.findByVersionId(version.getId());
        Set<String> sameSection = new HashSet<>();
        Set<String> busy = new HashSet<>();
        Map<String, Integer> loads = new HashMap<>();
        for (TimetableEntryEntity entry : scheduledEntries) {
            loads.merge(entry.getFacultyId(), 1, Integer::sum);
            if (Objects.equals(entry.getSectionId(), target.getSectionId()))
                sameSection.add(entry.getFacultyId());
            if (Objects.equals(entry.getTimeSlotId(), target.getTimeSlotId()))
                busy.add(entry.getFacultyId());
        }
        LocalDate referenceDate = lectureDate == null ? LocalDate.now() : lectureDate;
        LocalDate weekStart = referenceDate.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        for (SubstitutionRequestEntity assigned : requests.findByStatus("assigned")) {
            if (assigned.getAssignedFacultyId() != null && assigned.getLectureDate() != null
                    && !assigned.getLectureDate().isBefore(weekStart)
                    && !assigned.getLectureDate().isAfter(weekEnd))
                loads.merge(assigned.getAssignedFacultyId(), 1, Integer::sum);
        }
        Set<String> qualified = new HashSet<>();
        for (FacultyQualificationEntity qualification : qualifications.findAll()) {
            if (Objects.equals(qualification.getCourseId(), target.getCourseId()))
                qualified.add(qualification.getFacultyId());
        }
        Set<String> explicitSubstitutes = substitutionEligibility.findByCourseId(target.getCourseId()).stream()
                .map(FacultySubstitutionEligibilityEntity::getFacultyId)
                .collect(java.util.stream.Collectors.toSet());
        LocalDate targetDate = lectureDate;
        return faculty.findAll().stream()
                .filter(candidate -> Objects.equals(candidate.getInstitutionId(), version.getInstitutionId()))
                .filter(candidate -> !Objects.equals(candidate.getId(), requesterId))
                .filter(candidate -> !busy.contains(candidate.getId()))
                .filter(candidate -> sameSection.contains(candidate.getId()) || qualified.contains(candidate.getId())
                        || explicitSubstitutes.contains(candidate.getId()))
                .filter(candidate -> candidate.getMaxWeeklyLoad() == null
                        || loads.getOrDefault(candidate.getId(), 0) < candidate.getMaxWeeklyLoad())
                .filter(candidate -> !hasAssignedSubstitutionConflict(candidate.getId(), target, targetDate))
                .map(candidate -> new RankedFaculty(candidate,
                        sameSection.contains(candidate.getId()) ? 1 : qualified.contains(candidate.getId()) ? 2 : 3,
                        loads.getOrDefault(candidate.getId(), 0)))
                .sorted(Comparator.comparingInt(RankedFaculty::priority)
                        .thenComparingInt(RankedFaculty::weeklyLoad)
                        .thenComparing(candidate -> candidate.faculty().getId()))
                .toList();
    }

    private boolean hasAssignedSubstitutionConflict(String facultyId, TimetableEntryEntity target, LocalDate lectureDate) {
        if (lectureDate == null) return false;
        for (SubstitutionRequestEntity assigned : requests.findByAssignedFacultyIdAndStatus(facultyId, "assigned")) {
            if (!lectureDate.equals(assigned.getLectureDate())) continue;
            TimetableEntryEntity assignedEntry = entries.findById(assigned.getTimetableEntryId()).orElse(null);
            if (assignedEntry != null && Objects.equals(assignedEntry.getTimeSlotId(), target.getTimeSlotId()))
                return true;
        }
        return false;
    }

    private boolean assignIfCurrentlyEligible(SubstitutionRequestEntity request, String facultyId,
                                               String assignedByUserId, String assignmentSource) {
        faculty.findByIdForUpdate(facultyId).orElse(null);
        if (request.getLectureDate() == null) return false;
        TimetableVersionEntity version = publishedVersion();
        TimetableEntryEntity target = publishedEntry(request.getTimetableEntryId(), version);
        List<RankedFaculty> eligible = rankCandidates(version, target, request.getRequesterFacultyId(),
                request.getLectureDate());
        RankedFaculty selected = eligible.stream()
                .filter(candidate -> Objects.equals(candidate.faculty().getId(), facultyId))
                .findFirst().orElse(null);
        if (selected == null) return false;

        LocalDateTime now = LocalDateTime.now();
        request.setStatus("assigned");
        request.setAssignedFacultyId(facultyId);
        request.setAdminInterventionRequired(false);
        request.setAssignedAt(now);
        request.setAssignedByUserId(assignedByUserId);
        request.setAssignmentSource(assignmentSource);
        requests.save(request);

        Optional<SubstitutionCandidateEntity> existingCandidate =
                candidates.findByRequestIdAndFacultyId(request.getId(), facultyId);
        if ("faculty_acceptance".equals(assignmentSource)) {
            SubstitutionCandidateEntity candidate = existingCandidate.orElseGet(SubstitutionCandidateEntity::new);
            candidate.setRequestId(request.getId());
            candidate.setFacultyId(facultyId);
            candidate.setPriority(selected.priority());
            candidate.setResponse("accepted");
            candidate.setRespondedAt(now);
            candidates.save(candidate);
        } else if (existingCandidate.isEmpty()) {
            SubstitutionCandidateEntity candidate = new SubstitutionCandidateEntity();
            candidate.setRequestId(request.getId());
            candidate.setFacultyId(facultyId);
            candidate.setPriority(selected.priority());
            candidate.setResponse("pending");
            candidates.save(candidate);
        }
        return true;
    }

    private SubstitutionRequestEntity lockedRequest(String id) {
        return requests.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Substitution request not found"));
    }

    private String publicStatus(SubstitutionRequestEntity request) {
        return request.isAdminInterventionRequired() ? "pending_admin" : request.getStatus();
    }

    private record RankedFaculty(FacultyEntity faculty, int priority, int weeklyLoad) {
    }

    @Transactional(readOnly = true)
    public List<MySubstitutionResponse> myRequests(String facultyId) {
        return requests.findByRequesterFacultyIdOrderByCreatedAtDesc(facultyId).stream().map(r -> {
            String assignedName = r.getAssignedFacultyId() == null ? null
                    : faculty.findById(r.getAssignedFacultyId()).map(FacultyEntity::getName).orElse(null);
            return new MySubstitutionResponse(r.getId(), r.getTimetableEntryId(), publicStatus(r),
                    r.getAssignedFacultyId(), assignedName, r.getLectureDate());
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<CoveringSubstitutionResponse> covering(String facultyId) {
        return requests.findByAssignedFacultyIdAndStatus(facultyId, "assigned").stream().map(this::coveringMap).toList();
    }

    @Transactional(readOnly = true)
    public List<SubstitutionInboxResponse> inbox(String facultyId) {
        List<SubstitutionInboxResponse> out = new ArrayList<>();
        for (SubstitutionCandidateEntity c : candidates.findByFacultyIdAndResponse(facultyId, "pending")) {
            SubstitutionRequestEntity r = requests.findById(c.getRequestId()).orElse(null);
            if (r == null || !"open".equals(r.getStatus()) || !r.getDeadline().isAfter(LocalDateTime.now())) continue;
            TimetableEntryEntity e = entries.findById(r.getTimetableEntryId()).orElse(null);
            if (e == null) continue;
            CourseEntity course = courses.findById(e.getCourseId()).orElseThrow();
            SectionEntity section = sections.findById(e.getSectionId()).orElseThrow();
            RoomEntity room = rooms.findById(e.getRoomId()).orElseThrow();
            TimeSlotEntity timeSlot = slots.findById(e.getTimeSlotId()).orElseThrow();
            String requesterName = faculty.findById(r.getRequesterFacultyId())
                    .map(FacultyEntity::getName).orElse("Colleague");
            out.add(new SubstitutionInboxResponse(e.getId(), e.getId(), e.getSectionId(), e.getCourseId(),
                    e.getTimeSlotId(), course.getCode(), course.getName(), room.getName(), section.getName(),
                    e.getIsElective(), e.getBatch(), timeSlot.getDayOfWeek(), timeSlot.getPeriod(),
                    timeSlot.getStartsAt(), timeSlot.getEndsAt(), c.getId(), r.getId(), c.getPriority(),
                    r.getDeadline(), requesterName, r.getLectureDate(), r.getReason()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<AdminSubstitutionResponse> adminRequests() {
        return requests.findAll().stream().sorted(Comparator.comparing(SubstitutionRequestEntity::getCreatedAt).reversed()).map(r -> {
            TimetableEntryEntity e = entries.findById(r.getTimetableEntryId()).orElse(null);
            List<SubstitutionCandidateResponse> candidateRows = candidates.findByRequestId(r.getId()).stream().map(c ->
                    new SubstitutionCandidateResponse(c.getFacultyId(), faculty.findById(c.getFacultyId())
                            .map(FacultyEntity::getName).orElse(""), c.getPriority(), c.getResponse(),
                            Objects.toString(c.getRespondedAt(), ""), false, null)).toList();
            if (("open".equals(r.getStatus()) || r.isAdminInterventionRequired())
                    && r.getLectureDate() != null && e != null) {
                TimetableVersionEntity currentPublished = versions.findByStatusOrderByCreatedAtDesc("published")
                        .stream().findFirst().orElse(null);
                List<RankedFaculty> eligibleNow = currentPublished != null
                        && currentPublished.getId().equals(e.getVersionId())
                        ? rankCandidates(currentPublished, e, r.getRequesterFacultyId(), r.getLectureDate())
                        : List.of();
                Map<String, RankedFaculty> eligibleById = new HashMap<>();
                eligibleNow.forEach(candidate -> eligibleById.put(candidate.faculty().getId(), candidate));
                Map<String, SubstitutionCandidateResponse> historicalById = new HashMap<>();
                candidateRows.forEach(candidate -> historicalById.put(candidate.facultyId(), candidate));
                List<SubstitutionCandidateResponse> currentRows = new ArrayList<>();
                for (RankedFaculty candidate : eligibleNow) {
                    SubstitutionCandidateResponse historical = historicalById.get(candidate.faculty().getId());
                    currentRows.add(new SubstitutionCandidateResponse(candidate.faculty().getId(),
                            candidate.faculty().getName(), candidate.priority(),
                            historical == null ? "not_invited" : historical.response(),
                            historical == null ? "" : historical.respondedAt(), true, candidate.weeklyLoad()));
                }
                for (SubstitutionCandidateResponse historical : candidateRows) {
                    if (!eligibleById.containsKey(historical.facultyId())) currentRows.add(historical);
                }
                candidateRows = currentRows;
            }
            String requesterName = faculty.findById(r.getRequesterFacultyId()).map(FacultyEntity::getName).orElse("");
            String requesterEmail = faculty.findById(r.getRequesterFacultyId()).map(FacultyEntity::getEmail).orElse("");
            String assignedName = r.getAssignedFacultyId() == null ? null
                    : faculty.findById(r.getAssignedFacultyId()).map(FacultyEntity::getName).orElse(null);
            if (e == null) return new AdminSubstitutionResponse(null, null, null, null, null, null, null,
                    null, null, null, null, null, null, null, null, r.getId(), r.getCreatedAt(), publicStatus(r),
                    r.getReason(), r.getDeadline(), requesterName, requesterEmail, assignedName, candidateRows,
                    r.getLectureDate(), r.getAssignedAt(), r.getAssignmentSource());
            CourseEntity course = courses.findById(e.getCourseId()).orElseThrow();
            RoomEntity room = rooms.findById(e.getRoomId()).orElseThrow();
            SectionEntity section = sections.findById(e.getSectionId()).orElseThrow();
            TimeSlotEntity timeSlot = slots.findById(e.getTimeSlotId()).orElseThrow();
            return new AdminSubstitutionResponse(e.getId(), e.getId(), e.getSectionId(), e.getCourseId(),
                    e.getTimeSlotId(), course.getCode(), course.getName(), room.getName(), section.getName(),
                    e.getIsElective(), e.getBatch(), timeSlot.getDayOfWeek(), timeSlot.getPeriod(),
                    timeSlot.getStartsAt(), timeSlot.getEndsAt(), r.getId(), r.getCreatedAt(), publicStatus(r),
                    r.getReason(), r.getDeadline(), requesterName, requesterEmail, assignedName, candidateRows,
                    r.getLectureDate(), r.getAssignedAt(), r.getAssignmentSource());
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<SubstitutionPenaltyResponse> penaltiesList() {
        return penalties.findAll().stream().sorted(Comparator.comparing(SubstitutionPenaltyEntity::getCreatedAt).reversed()).limit(200).map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("created_at", p.getCreatedAt());
            m.put("reason", p.getReason());
            m.put("faculty_name", faculty.findById(p.getFacultyId()).map(FacultyEntity::getName).orElse(""));
            m.put("course_code", p.getRequestId() == null ? "—" : requests.findById(p.getRequestId()).flatMap(r -> entries.findById(r.getTimetableEntryId())).flatMap(e -> courses.findById(e.getCourseId())).map(CourseEntity::getCode).orElse("—"));
            return new SubstitutionPenaltyResponse((String) m.get("id"), (LocalDateTime) m.get("created_at"),
                    (String) m.get("reason"), (String) m.get("faculty_name"), (String) m.get("course_code"));
        }).toList();
    }

    @Transactional
    public void clearAll() {
        penalties.deleteAllInBatch();
        candidates.deleteAllInBatch();
        requests.deleteAllInBatch();
    }

    private CoveringSubstitutionResponse coveringMap(SubstitutionRequestEntity r) {
        TimetableEntryEntity e = entries.findById(r.getTimetableEntryId()).orElseThrow();
        return details(e, r.getId(), faculty.findById(r.getRequesterFacultyId())
                .map(FacultyEntity::getName).orElse("Colleague"));
    }

    private CoveringSubstitutionResponse details(TimetableEntryEntity e, String requestId, String requesterName) {
        CourseEntity c = courses.findById(e.getCourseId()).orElseThrow();
        SectionEntity s = sections.findById(e.getSectionId()).orElseThrow();
        RoomEntity r = rooms.findById(e.getRoomId()).orElseThrow();
        TimeSlotEntity t = slots.findById(e.getTimeSlotId()).orElseThrow();
        return new CoveringSubstitutionResponse(e.getId(), e.getId(), e.getSectionId(), e.getCourseId(),
                e.getTimeSlotId(), c.getCode(), c.getName(), r.getName(), s.getName(), e.getIsElective(),
                e.getBatch(), t.getDayOfWeek(), t.getPeriod(), t.getStartsAt(), t.getEndsAt(), requestId,
                requesterName);
    }
}
