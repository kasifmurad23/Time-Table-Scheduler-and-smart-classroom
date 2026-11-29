package com.tssc.backend.service;

import com.tssc.backend.dto.request.CreateTimetableVersionRequest;
import com.tssc.backend.dto.request.TimetableEntryRequest;
import com.tssc.backend.entity.TimetableEntryEntity;
import com.tssc.backend.entity.TimetableVersionEntity;
import com.tssc.backend.repository.*;
import com.tssc.backend.dto.response.TimetableDetailsResponse;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse.CourseLabel;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse.FacultyLabel;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse.RoomLabel;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse.SectionLabel;
import com.tssc.backend.dto.response.TimetableEntryDetailsResponse.TimeSlotLabel;
import com.tssc.backend.dto.response.TimetableVersionResponse;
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
    public TimetableVersionResponse create(CreateTimetableVersionRequest req, String userId) {
        if (!institutions.existsById(req.institutionId())) throw new NoSuchElementException("Institution not found");
        TimetableVersionEntity v = new TimetableVersionEntity();
        v.setInstitutionId(req.institutionId());
        v.setStatus("draft");
        v.setCreatedBy(userId);
        v.setCreatedAt(LocalDateTime.now());
        v.setViolations(req.violations() == null ? Map.of() : req.violations());
        return versionMap(versions.save(v));
    }

    @Transactional(readOnly = true)
    public boolean institutionExists(String institutionId) {
        return institutionId != null && institutions.existsById(institutionId);
    }

    @Transactional
    public TimetableVersionResponse createGenerated(CreateTimetableVersionRequest versionRequest,
                                                     List<TimetableEntryRequest> entryRequests,
                                                     String userId) {
        if (entryRequests == null || entryRequests.isEmpty())
            throw new IllegalArgumentException("A generated timetable must contain at least one session");
        TimetableVersionResponse version = create(versionRequest, userId);
        List<TimetableEntryDetailsResponse> savedEntries = addEntries(version.id(), entryRequests);
        if (savedEntries.size() != entryRequests.size())
            throw new IllegalStateException("Not all generated timetable sessions were persisted");
        return version;
    }

    @Transactional
    public List<TimetableEntryDetailsResponse> addEntries(String versionId, List<TimetableEntryRequest> request) {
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
    public List<TimetableVersionResponse> list(boolean admin) {
        return (admin ? versions.findAll(Sort.by(Sort.Direction.DESC, "createdAt")) : versions.findByStatusOrderByCreatedAtDesc("published")).stream().map(this::versionMap).toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryDetailsResponse> facultyEntries(String facultyId) {
        TimetableVersionEntity v = versions.findByStatusOrderByCreatedAtDesc("published").stream().findFirst().orElseThrow(() -> new IllegalStateException("No published timetable currently active."));
        return entries.findByVersionId(v.getId()).stream().filter(e -> facultyId.equals(e.getFacultyId())).map(this::entryMap).toList();
    }

    @Transactional(readOnly = true)
    public TimetableDetailsResponse get(String id, boolean admin) {
        TimetableVersionEntity v = versions.findById(id).orElseThrow(() -> new NoSuchElementException("Timetable version not found"));
        if (!admin && !"published".equals(v.getStatus()))
            throw new NoSuchElementException("Timetable version not found");
        return new TimetableDetailsResponse(v.getId(), v.getInstitutionId(), v.getStatus(), v.getCreatedBy(),
                v.getCreatedAt(), v.getPublishedAt(), v.getViolations() == null ? Map.of() : v.getViolations(),
                entries.findByVersionId(id).stream().map(this::entryMap).toList());
    }

    @Transactional
    public TimetableVersionResponse publish(String id, String status) {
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

    private TimetableVersionResponse versionMap(TimetableVersionEntity v) {
        return new TimetableVersionResponse(v.getId(), v.getInstitutionId(), v.getStatus(), v.getCreatedBy(),
                v.getCreatedAt(), v.getPublishedAt(), v.getViolations() == null ? Map.of() : v.getViolations());
    }

    private TimetableEntryDetailsResponse entryMap(TimetableEntryEntity e) {
        SectionLabel section = sections.findById(e.getSectionId())
                .map(s -> new SectionLabel(s.getId(), s.getName(), s.getSemester())).orElse(null);
        CourseLabel course = courses.findById(e.getCourseId())
                .map(c -> new CourseLabel(c.getId(), c.getCode(), c.getName())).orElse(null);
        FacultyLabel teacher = faculty.findById(e.getFacultyId())
                .map(f -> new FacultyLabel(f.getId(), f.getName(), f.getEmail())).orElse(null);
        RoomLabel room = rooms.findById(e.getRoomId())
                .map(r -> new RoomLabel(r.getId(), r.getName(), r.getRoomType())).orElse(null);
        TimeSlotLabel timeSlot = slots.findById(e.getTimeSlotId())
                .map(t -> new TimeSlotLabel(t.getId(), t.getDayOfWeek(), t.getPeriod(), t.getStartsAt(), t.getEndsAt())).orElse(null);
        return new TimetableEntryDetailsResponse(e.getId(), e.getVersionId(), e.getSectionId(), e.getCourseId(),
                e.getFacultyId(), e.getRoomId(), e.getTimeSlotId(), e.getBatch(), e.getIsElective(),
                section, course, teacher, room, timeSlot);
    }
}
