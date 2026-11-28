package com.tssc.backend.service;

import com.tssc.backend.EmailService;
import com.tssc.backend.dto.ApiDtos.SendEmailRequest;
import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SubstitutionService {
    private final SubstitutionRequestRepository requests;
    private final SubstitutionCandidateRepository candidates;
    private final SubstitutionPenaltyRepository penalties;
    private final TimetableVersionRepository versions;
    private final TimetableEntryRepository entries;
    private final FacultyQualificationRepository qualifications;
    private final FacultyRepository faculty;
    private final CourseRepository courses;
    private final SectionRepository sections;
    private final RoomRepository rooms;
    private final TimeSlotRepository slots;
    private final EmailService email;

    public SubstitutionService(SubstitutionRequestRepository sr, SubstitutionCandidateRepository sc, SubstitutionPenaltyRepository sp, TimetableVersionRepository tv, TimetableEntryRepository te, FacultyQualificationRepository q, FacultyRepository f, CourseRepository c, SectionRepository s, RoomRepository r, TimeSlotRepository ts, EmailService email) {
        requests = sr;
        candidates = sc;
        penalties = sp;
        versions = tv;
        entries = te;
        qualifications = q;
        faculty = f;
        courses = c;
        sections = s;
        rooms = r;
        slots = ts;
        this.email = email;
    }

    @Transactional
    public Map<String, Object> create(String requesterId, String entryId, String reason) {
        TimetableVersionEntity version = versions.findByStatusOrderByCreatedAtDesc("published").stream().findFirst().orElseThrow(() -> new IllegalStateException("No published timetable."));
        TimetableEntryEntity target = entries.findById(entryId).orElseThrow(() -> new NoSuchElementException("Timetable entry not found"));
        if (!target.getVersionId().equals(version.getId()))
            throw new NoSuchElementException("Timetable entry not found");
        if (!requesterId.equals(target.getFacultyId()))
            throw new org.springframework.security.access.AccessDeniedException("You can only request substitution for your own class.");
        if (requests.findFirstByTimetableEntryIdAndStatus(entryId, "open").isPresent())
            throw new IllegalStateException("A substitution request is already active and open for this scheduled lecture.");
        List<FacultyEntity> all = faculty.findAll();
        Set<String> sameSection = new HashSet<>(), qualified = new HashSet<>(), busy = new HashSet<>();
        Map<String, Integer> loads = new HashMap<>();
        for (TimetableEntryEntity e : entries.findByVersionId(version.getId())) {
            loads.merge(e.getFacultyId(), 1, Integer::sum);
            if (e.getSectionId().equals(target.getSectionId())) sameSection.add(e.getFacultyId());
            if (e.getTimeSlotId().equals(target.getTimeSlotId())) busy.add(e.getFacultyId());
        }
        for (FacultyQualificationEntity q : qualifications.findAll())
            if (q.getCourseId().equals(target.getCourseId())) qualified.add(q.getFacultyId());
        List<FacultyEntity> ranked = all.stream().filter(f -> !f.getId().equals(requesterId) && !busy.contains(f.getId())).sorted(Comparator.comparingInt((FacultyEntity f) -> sameSection.contains(f.getId()) ? 1 : qualified.contains(f.getId()) ? 2 : 3).thenComparingInt(f -> loads.getOrDefault(f.getId(), 0))).toList();
        if (ranked.isEmpty())
            throw new IllegalStateException("No available substitute candidates (all colleagues busy or unqualified).");
        LocalDateTime now = LocalDateTime.now();
        SubstitutionRequestEntity req = new SubstitutionRequestEntity();
        req.setInstitutionId(version.getInstitutionId());
        req.setRequesterFacultyId(requesterId);
        req.setTimetableEntryId(entryId);
        req.setReason(reason);
        req.setDeadline(now.plusHours(2));
        req.setStatus("open");
        req.setCreatedAt(now);
        requests.save(req);
        FacultyEntity requester = faculty.findById(requesterId).orElseThrow();
        CourseEntity course = courses.findById(target.getCourseId()).orElseThrow();
        TimeSlotEntity slot = slots.findById(target.getTimeSlotId()).orElseThrow();
        String courseLabel = course.getCode() + " - " + course.getName();
        int priority = 0;
        for (FacultyEntity f : ranked) {
            priority = sameSection.contains(f.getId()) ? 1 : qualified.contains(f.getId()) ? 2 : 3;
            SubstitutionCandidateEntity c = new SubstitutionCandidateEntity();
            c.setRequestId(req.getId());
            c.setFacultyId(f.getId());
            c.setPriority(priority);
            c.setResponse("pending");
            candidates.save(c);
            String body = "<p>" + requester.getName() + " requested coverage for " + courseLabel + " at period " + slot.getPeriod() + ". Please respond in the TS-SC faculty portal before " + req.getDeadline() + ".</p>";
            email.send(new SendEmailRequest(f.getEmail(), f.getName(), "[TS-SC] Substitution request for " + courseLabel, body, null));
        }
        return Map.of("id", req.getId(), "status", req.getStatus(), "deadline", req.getDeadline());
    }

    @Transactional
    public Map<String, Object> respond(String facultyId, String requestId, String response) {
        SubstitutionRequestEntity req = requests.findById(requestId).orElseThrow(() -> new NoSuchElementException("Substitution request not found"));
        if (!"open".equals(req.getStatus())) throw new IllegalStateException("This request is no longer open.");
        if (req.getDeadline().isBefore(LocalDateTime.now())) {
            finalize(req);
            throw new IllegalStateException("This substitution request has passed its deadline.");
        }
        SubstitutionCandidateEntity cand = candidates.findByRequestIdAndFacultyId(requestId, facultyId).orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("You are not a candidate for this request."));
        if (!"pending".equals(cand.getResponse())) throw new IllegalStateException("You have already responded.");
        cand.setResponse(response);
        cand.setRespondedAt(LocalDateTime.now());
        candidates.save(cand);
        if ("accepted".equals(response)) {
            req.setStatus("assigned");
            req.setAssignedFacultyId(facultyId);
            requests.save(req);
        }
        return Map.of("status", req.getStatus(), "response", response);
    }

    @Transactional
    public boolean resolveIfReady(String id) {
        SubstitutionRequestEntity req = requests.findById(id).orElseThrow(() -> new NoSuchElementException("Substitution request not found"));
        if (!"open".equals(req.getStatus())) return false;
        List<SubstitutionCandidateEntity> rows = candidates.findByRequestId(id);
        Optional<SubstitutionCandidateEntity> accepted = rows.stream().filter(c -> "accepted".equals(c.getResponse())).min(Comparator.comparingInt(SubstitutionCandidateEntity::getPriority).thenComparing(c -> c.getRespondedAt() == null ? LocalDateTime.MAX : c.getRespondedAt()));
        if (accepted.isPresent()) {
            req.setStatus("assigned");
            req.setAssignedFacultyId(accepted.get().getFacultyId());
            requests.save(req);
            return true;
        }
        if (req.getDeadline().isAfter(LocalDateTime.now())) return false;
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
        requests.save(r);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> myRequests(String facultyId) {
        return requests.findByRequesterFacultyIdOrderByCreatedAtDesc(facultyId).stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("timetable_entry_id", r.getTimetableEntryId());
            m.put("status", r.getStatus());
            m.put("assigned_faculty_id", r.getAssignedFacultyId());
            m.put("assigned_name", r.getAssignedFacultyId() == null ? null : faculty.findById(r.getAssignedFacultyId()).map(FacultyEntity::getName).orElse(null));
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> covering(String facultyId) {
        return requests.findByAssignedFacultyIdAndStatus(facultyId, "assigned").stream().map(this::coveringMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> inbox(String facultyId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (SubstitutionCandidateEntity c : candidates.findByFacultyIdAndResponse(facultyId, "pending")) {
            SubstitutionRequestEntity r = requests.findById(c.getRequestId()).orElse(null);
            if (r == null || !"open".equals(r.getStatus()) || !r.getDeadline().isAfter(LocalDateTime.now())) continue;
            TimetableEntryEntity e = entries.findById(r.getTimetableEntryId()).orElse(null);
            if (e == null) continue;
            Map<String, Object> m = details(e);
            m.put("candidate_id", c.getId());
            m.put("request_id", r.getId());
            m.put("priority", c.getPriority());
            m.put("deadline", r.getDeadline());
            m.put("requester_name", faculty.findById(r.getRequesterFacultyId()).map(FacultyEntity::getName).orElse("Colleague"));
            out.add(m);
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> adminRequests() {
        return requests.findAll().stream().sorted(Comparator.comparing(SubstitutionRequestEntity::getCreatedAt).reversed()).limit(20).map(r -> {
            TimetableEntryEntity e = entries.findById(r.getTimetableEntryId()).orElse(null);
            Map<String, Object> m = e == null ? new LinkedHashMap<>() : details(e);
            m.put("id", r.getId());
            m.put("created_at", r.getCreatedAt());
            m.put("status", r.getStatus());
            m.put("reason", r.getReason());
            m.put("deadline", r.getDeadline());
            m.put("requester_name", faculty.findById(r.getRequesterFacultyId()).map(FacultyEntity::getName).orElse(""));
            m.put("requester_email", faculty.findById(r.getRequesterFacultyId()).map(FacultyEntity::getEmail).orElse(""));
            m.put("assigned_name", r.getAssignedFacultyId() == null ? null : faculty.findById(r.getAssignedFacultyId()).map(FacultyEntity::getName).orElse(null));
            m.put("candidates", candidates.findByRequestId(r.getId()).stream().map(c -> Map.of("faculty_id", c.getFacultyId(), "faculty_name", faculty.findById(c.getFacultyId()).map(FacultyEntity::getName).orElse(""), "priority", c.getPriority(), "response", c.getResponse(), "responded_at", Objects.toString(c.getRespondedAt(), ""))).toList());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> penaltiesList() {
        return penalties.findAll().stream().sorted(Comparator.comparing(SubstitutionPenaltyEntity::getCreatedAt).reversed()).limit(200).map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("created_at", p.getCreatedAt());
            m.put("reason", p.getReason());
            m.put("faculty_name", faculty.findById(p.getFacultyId()).map(FacultyEntity::getName).orElse(""));
            m.put("course_code", p.getRequestId() == null ? "—" : requests.findById(p.getRequestId()).flatMap(r -> entries.findById(r.getTimetableEntryId())).flatMap(e -> courses.findById(e.getCourseId())).map(CourseEntity::getCode).orElse("—"));
            return m;
        }).toList();
    }

    @Transactional
    public void clearAll() {
        penalties.deleteAllInBatch();
        candidates.deleteAllInBatch();
        requests.deleteAllInBatch();
    }

    private Map<String, Object> coveringMap(SubstitutionRequestEntity r) {
        TimetableEntryEntity e = entries.findById(r.getTimetableEntryId()).orElseThrow();
        Map<String, Object> m = details(e);
        m.put("id", r.getId());
        m.put("requester_name", faculty.findById(r.getRequesterFacultyId()).map(FacultyEntity::getName).orElse("Colleague"));
        return m;
    }

    private Map<String, Object> details(TimetableEntryEntity e) {
        CourseEntity c = courses.findById(e.getCourseId()).orElseThrow();
        SectionEntity s = sections.findById(e.getSectionId()).orElseThrow();
        RoomEntity r = rooms.findById(e.getRoomId()).orElseThrow();
        TimeSlotEntity t = slots.findById(e.getTimeSlotId()).orElseThrow();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("timetable_entry_id", e.getId());
        m.put("entry_id", e.getId());
        m.put("section_id", e.getSectionId());
        m.put("course_id", e.getCourseId());
        m.put("time_slot_id", e.getTimeSlotId());
        m.put("course_code", c.getCode());
        m.put("course_name", c.getName());
        m.put("room_name", r.getName());
        m.put("section_name", s.getName());
        m.put("is_elective", e.getIsElective());
        m.put("batch", e.getBatch());
        m.put("day_of_week", t.getDayOfWeek());
        m.put("period", t.getPeriod());
        m.put("starts_at", t.getStartsAt());
        m.put("ends_at", t.getEndsAt());
        return m;
    }
}
