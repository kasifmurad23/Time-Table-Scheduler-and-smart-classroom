package com.tssc.backend.service;

import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SectionAccessService {
    private final SectionRepository sections;
    private final ProgramRepository programs;
    private final TimetableVersionRepository versions;
    private final TimetableEntryRepository entries;
    private final CourseRepository courses;
    private final RoomRepository rooms;
    private final FacultyRepository faculty;
    private final TimeSlotRepository slots;
    private final SubstitutionRequestRepository requests;
    private final PasswordEncoder encoder;

    public SectionAccessService(SectionRepository s, ProgramRepository p, TimetableVersionRepository v, TimetableEntryRepository e, CourseRepository c, RoomRepository r, FacultyRepository f, TimeSlotRepository t, SubstitutionRequestRepository sr, PasswordEncoder pe) {
        sections = s;
        programs = p;
        versions = v;
        entries = e;
        courses = c;
        rooms = r;
        faculty = f;
        slots = t;
        requests = sr;
        encoder = pe;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> access(String code, String passkey) {
        SectionEntity section = sections.findByCodeIgnoreCase(code.trim()).orElse(null);
        if (section == null || section.getPasskeyHash() == null || !encoder.matches(passkey.trim(), section.getPasskeyHash()))
            return Map.of("success", false, "error", "Invalid section code or passkey. Please check with your Class Coordinator.");
        Map<String, Object> sec = new LinkedHashMap<>();
        sec.put("id", section.getId());
        sec.put("name", section.getName());
        sec.put("code", section.getCode());
        sec.put("semester", section.getSemester());
        sec.put("strength", section.getStrength());
        sec.put("batch_count", section.getBatchCount());
        sec.put("program_name", programs.findById(section.getProgramId()).map(ProgramEntity::getName).orElse(""));
        TimetableVersionEntity published = versions.findByStatusOrderByCreatedAtDesc("published").stream().findFirst().orElse(null);
        if (published == null) return response(sec, false, List.of(), List.of());
        List<Map<String, Object>> rows = entries.findByVersionIdAndSectionId(published.getId(), section.getId()).stream().map(this::publicEntry).toList();
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> todays = new ArrayList<>();
        for (var req : requests.findByCreatedAtBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay())) {
            TimetableEntryEntity entry = entries.findById(req.getTimetableEntryId()).orElse(null);
            if (entry != null && entry.getSectionId().equals(section.getId())) todays.add(publicSub(req, entry));
        }
        return response(sec, true, rows, todays);
    }

    private Map<String, Object> response(Map<String, Object> section, boolean has, List<?> entries, List<?> subs) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", true);
        m.put("section", section);
        m.put("has_published_timetable", has);
        m.put("entries", entries);
        m.put("today_substitutions", subs);
        return m;
    }

    private Map<String, Object> publicEntry(TimetableEntryEntity e) {
        CourseEntity c = courses.findById(e.getCourseId()).orElseThrow();
        RoomEntity r = rooms.findById(e.getRoomId()).orElseThrow();
        FacultyEntity f = faculty.findById(e.getFacultyId()).orElseThrow();
        TimeSlotEntity t = slots.findById(e.getTimeSlotId()).orElseThrow();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("batch", e.getBatch());
        m.put("is_elective", e.getIsElective());
        m.put("course_code", c.getCode());
        m.put("course_name", c.getName());
        m.put("room_name", r.getName());
        m.put("room_type", r.getRoomType());
        m.put("faculty_name", f.getName());
        m.put("faculty_id", f.getId());
        m.put("day_of_week", t.getDayOfWeek());
        m.put("period", t.getPeriod());
        m.put("start_time", t.getStartsAt());
        m.put("end_time", t.getEndsAt());
        return m;
    }

    private Map<String, Object> publicSub(SubstitutionRequestEntity r, TimetableEntryEntity e) {
        Map<String, Object> m = new LinkedHashMap<>();
        TimeSlotEntity t = slots.findById(e.getTimeSlotId()).orElseThrow();
        CourseEntity c = courses.findById(e.getCourseId()).orElseThrow();
        FacultyEntity original = faculty.findById(r.getRequesterFacultyId()).orElseThrow();
        FacultyEntity assigned = r.getAssignedFacultyId() == null ? null : faculty.findById(r.getAssignedFacultyId()).orElse(null);
        m.put("id", r.getId());
        m.put("entry_id", e.getId());
        m.put("date", r.getCreatedAt().toLocalDate().toString());
        m.put("status", r.getStatus());
        m.put("period", t.getPeriod());
        m.put("day_of_week", t.getDayOfWeek());
        m.put("start_time", t.getStartsAt());
        m.put("end_time", t.getEndsAt());
        m.put("course_name", c.getName());
        m.put("course_code", c.getCode());
        m.put("requester_name", original.getName());
        m.put("substitute_name", assigned == null ? null : assigned.getName());
        m.put("deadline", r.getDeadline());
        return m;
    }
}
