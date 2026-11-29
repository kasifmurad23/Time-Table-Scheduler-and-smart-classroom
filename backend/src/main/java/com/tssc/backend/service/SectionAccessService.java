package com.tssc.backend.service;

import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import com.tssc.backend.dto.response.SectionAccessResponse;
import com.tssc.backend.dto.response.SectionAccessResponse.SectionInfoResponse;
import com.tssc.backend.dto.response.SectionAccessResponse.SectionPublishedEntryResponse;
import com.tssc.backend.dto.response.SectionAccessResponse.SectionTodaySubstitutionResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
    public SectionAccessResponse access(String code, String passkey) {
        SectionEntity section = sections.findByCodeIgnoreCase(code.trim()).orElse(null);
        if (section == null || !section.isAccessActive() || section.getPasskeyHash() == null
                || !encoder.matches(passkey.trim(), section.getPasskeyHash()))
            return new SectionAccessResponse(false,
                    "Invalid section code or passkey. Please check with your Class Coordinator.",
                    null, null, null, null);
        SectionInfoResponse sectionInfo = new SectionInfoResponse(section.getId(), section.getName(), section.getCode(),
                section.getSemester(), section.getStrength(), section.getBatchCount(),
                programs.findById(section.getProgramId()).map(ProgramEntity::getName).orElse(""));
        TimetableVersionEntity published = versions.findByStatusOrderByCreatedAtDesc("published").stream().findFirst().orElse(null);
        if (published == null) return new SectionAccessResponse(true, null, sectionInfo, false, List.of(), List.of());
        List<SectionPublishedEntryResponse> rows = entries.findByVersionIdAndSectionId(published.getId(), section.getId()).stream().map(this::publicEntry).toList();
        LocalDate today = LocalDate.now();
        List<SectionTodaySubstitutionResponse> todays = new ArrayList<>();
        for (var req : requests.findByCreatedAtBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay())) {
            TimetableEntryEntity entry = entries.findById(req.getTimetableEntryId()).orElse(null);
            if (entry != null && entry.getSectionId().equals(section.getId())) todays.add(publicSub(req, entry));
        }
        return new SectionAccessResponse(true, null, sectionInfo, true, rows, todays);
    }

    private SectionPublishedEntryResponse publicEntry(TimetableEntryEntity e) {
        CourseEntity c = courses.findById(e.getCourseId()).orElseThrow();
        RoomEntity r = rooms.findById(e.getRoomId()).orElseThrow();
        FacultyEntity f = faculty.findById(e.getFacultyId()).orElseThrow();
        TimeSlotEntity t = slots.findById(e.getTimeSlotId()).orElseThrow();
        return new SectionPublishedEntryResponse(e.getId(), e.getBatch(), e.getIsElective(), c.getCode(), c.getName(),
                r.getName(), r.getRoomType(), f.getName(), f.getId(), t.getDayOfWeek(), t.getPeriod(),
                t.getStartsAt(), t.getEndsAt());
    }

    private SectionTodaySubstitutionResponse publicSub(SubstitutionRequestEntity r, TimetableEntryEntity e) {
        TimeSlotEntity t = slots.findById(e.getTimeSlotId()).orElseThrow();
        CourseEntity c = courses.findById(e.getCourseId()).orElseThrow();
        FacultyEntity original = faculty.findById(r.getRequesterFacultyId()).orElseThrow();
        FacultyEntity assigned = r.getAssignedFacultyId() == null ? null : faculty.findById(r.getAssignedFacultyId()).orElse(null);
        return new SectionTodaySubstitutionResponse(r.getId(), e.getId(), r.getCreatedAt().toLocalDate().toString(),
                r.getStatus(), t.getPeriod(), t.getDayOfWeek(), t.getStartsAt(), t.getEndsAt(), c.getName(),
                c.getCode(), original.getName(), assigned == null ? null : assigned.getName(), r.getDeadline());
    }
}
