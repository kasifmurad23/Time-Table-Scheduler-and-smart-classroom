package com.tssc.backend.service;

import com.tssc.backend.dto.request.CreateTimetableVersionRequest;
import com.tssc.backend.dto.request.TimetableEntryRequest;
import com.tssc.backend.entity.TimetableEntryEntity;
import com.tssc.backend.entity.TimetableVersionEntity;
import com.tssc.backend.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class TimetableService {
    private final TimetableVersionRepository versions;
    private final TimetableEntryRepository entries;
    private final InstitutionRepository institutions;
    private final SectionRepository sections;
    private final CourseRepository courses;
    private final FacultyRepository faculty;
    private final RoomRepository rooms;
    private final TimeSlotRepository slots;

    public TimetableService(TimetableVersionRepository v, TimetableEntryRepository e, InstitutionRepository i, SectionRepository s, CourseRepository c, FacultyRepository f, RoomRepository r, TimeSlotRepository t) {
        versions = v;
        entries = e;
        institutions = i;
        sections = s;
        courses = c;
        faculty = f;
        rooms = r;
        slots = t;
    }

    @Transactional
    public Map<String, Object> create(CreateTimetableVersionRequest req, String userId) {
        if (!institutions.existsById(req.institutionId())) throw new NoSuchElementException("Institution not found");
        TimetableVersionEntity v = new TimetableVersionEntity();
        v.setInstitutionId(req.institutionId());
        v.setStatus("draft");
        v.setCreatedBy(userId);
        v.setCreatedAt(LocalDateTime.now());
        v.setViolations(req.violations() == null ? Map.of() : req.violations());
        return versionMap(versions.save(v));
    }

    @Transactional
    public List<Map<String, Object>> addEntries(String versionId, List<TimetableEntryRequest> request) {
        TimetableVersionEntity version = versions.findById(versionId).orElseThrow(() -> new NoSuchElementException("Timetable version not found"));
        if (!"draft".equals(version.getStatus()))
            throw new IllegalStateException("Entries can only be added to a draft version");
        List<TimetableEntryEntity> batch = new ArrayList<>();
        for (var r : request) {
            require(sections.existsById(r.sectionId()), "Section");
            require(courses.existsById(r.courseId()), "Course");
            require(faculty.existsById(r.facultyId()), "Faculty");
            require(rooms.existsById(r.roomId()), "Room");
            require(slots.existsById(r.timeSlotId()), "Time slot");
            TimetableEntryEntity e = new TimetableEntryEntity();
            e.setVersionId(versionId);
            e.setSectionId(r.sectionId());
            e.setCourseId(r.courseId());
            e.setFacultyId(r.facultyId());
            e.setRoomId(r.roomId());
            e.setTimeSlotId(r.timeSlotId());
            e.setIsElective(Boolean.TRUE.equals(r.isElective()));
            e.setBatch(r.batch());
            batch.add(e);
        }
        return entries.saveAll(batch).stream().map(this::entryMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(boolean admin) {
        return (admin ? versions.findAll(Sort.by(Sort.Direction.DESC, "createdAt")) : versions.findByStatusOrderByCreatedAtDesc("published")).stream().map(this::versionMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> facultyEntries(String facultyId) {
        TimetableVersionEntity v = versions.findByStatusOrderByCreatedAtDesc("published").stream().findFirst().orElseThrow(() -> new IllegalStateException("No published timetable currently active."));
        return entries.findByVersionId(v.getId()).stream().filter(e -> facultyId.equals(e.getFacultyId())).map(this::entryMap).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(String id, boolean admin) {
        TimetableVersionEntity v = versions.findById(id).orElseThrow(() -> new NoSuchElementException("Timetable version not found"));
        if (!admin && !"published".equals(v.getStatus()))
            throw new NoSuchElementException("Timetable version not found");
        Map<String, Object> m = versionMap(v);
        m.put("entries", entries.findByVersionId(id).stream().map(this::entryMap).toList());
        return m;
    }

    @Transactional
    public Map<String, Object> publish(String id, String status) {
        TimetableVersionEntity v = versions.findById(id).orElseThrow(() -> new NoSuchElementException("Timetable version not found"));
        if ("published".equals(status)) {
            for (var old : versions.findByInstitutionIdAndStatus(v.getInstitutionId(), "published")) {
                old.setStatus("archived");
                versions.save(old);
            }
            v.setStatus("published");
            v.setPublishedAt(LocalDateTime.now());
        } else if ("draft".equals(status)) {
            v.setStatus("draft");
            v.setPublishedAt(null);
        } else if ("archived".equals(status)) {
            v.setStatus("archived");
        } else throw new IllegalArgumentException("Invalid timetable status");
        return versionMap(versions.save(v));
    }

    private void require(boolean ok, String kind) {
        if (!ok) throw new NoSuchElementException(kind + " not found");
    }

    private Map<String, Object> versionMap(TimetableVersionEntity v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", v.getId());
        m.put("institution_id", v.getInstitutionId());
        m.put("status", v.getStatus());
        m.put("created_by", v.getCreatedBy());
        m.put("created_at", v.getCreatedAt());
        m.put("published_at", v.getPublishedAt());
        m.put("violations", v.getViolations() == null ? Map.of() : v.getViolations());
        return m;
    }

    private Map<String, Object> entryMap(TimetableEntryEntity e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("version_id", e.getVersionId());
        m.put("section_id", e.getSectionId());
        m.put("course_id", e.getCourseId());
        m.put("faculty_id", e.getFacultyId());
        m.put("room_id", e.getRoomId());
        m.put("time_slot_id", e.getTimeSlotId());
        m.put("batch", e.getBatch());
        m.put("is_elective", e.getIsElective());
        m.put("sections", sections.findById(e.getSectionId()).map(s -> Map.of("id", s.getId(), "name", s.getName(), "semester", s.getSemester())).orElse(null));
        m.put("courses", courses.findById(e.getCourseId()).map(c -> Map.of("id", c.getId(), "code", c.getCode(), "name", c.getName())).orElse(null));
        m.put("faculty", faculty.findById(e.getFacultyId()).map(f -> Map.of("id", f.getId(), "name", f.getName(), "email", f.getEmail())).orElse(null));
        m.put("rooms", rooms.findById(e.getRoomId()).map(r -> Map.of("id", r.getId(), "name", r.getName(), "room_type", r.getRoomType())).orElse(null));
        m.put("time_slots", slots.findById(e.getTimeSlotId()).map(t -> Map.of("id", t.getId(), "day_of_week", t.getDayOfWeek(), "period", t.getPeriod(), "starts_at", t.getStartsAt(), "ends_at", t.getEndsAt())).orElse(null));
        return m;
    }
}
