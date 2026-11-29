package com.tssc.backend.service;

import com.tssc.backend.dto.response.TimetableSnapshotResponse;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.Course;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.Faculty;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.Qualification;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.Room;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.Section;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.SectionCourse;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.TimeSlot;
import com.tssc.backend.dto.response.TimetableSnapshotResponse.Weights;
import com.tssc.backend.entity.ElectiveSlotBlockEntity;
import com.tssc.backend.entity.SchedulingConstraintEntity;
import com.tssc.backend.entity.DepartmentEntity;
import com.tssc.backend.entity.ProgramEntity;
import com.tssc.backend.entity.SectionEntity;
import com.tssc.backend.entity.CourseEntity;
import com.tssc.backend.entity.FacultyEntity;
import com.tssc.backend.entity.TimeSlotEntity;
import com.tssc.backend.entity.SectionCourseEntity;
import com.tssc.backend.entity.FacultyQualificationEntity;
import com.tssc.backend.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class TimetableSnapshotService {
    private final InstitutionRepository institutions;
    private final DepartmentRepository departments;
    private final ProgramRepository programs;
    private final SectionRepository sections;
    private final CourseRepository courses;
    private final SectionCourseRepository sectionCourses;
    private final FacultyRepository faculty;
    private final RoomRepository rooms;
    private final TimeSlotRepository slots;
    private final FacultyQualificationRepository qualifications;
    private final ElectiveSlotBlockRepository electiveBlocks;
    private final SchedulingConstraintRepository constraints;

    public TimetableSnapshotService(InstitutionRepository i, DepartmentRepository d, ProgramRepository p,
                                    SectionRepository s, CourseRepository c, SectionCourseRepository sc,
                                    FacultyRepository f, RoomRepository r, TimeSlotRepository t,
                                    FacultyQualificationRepository q, ElectiveSlotBlockRepository e,
                                    SchedulingConstraintRepository x) {
        institutions = i;
        departments = d;
        programs = p;
        sections = s;
        courses = c;
        sectionCourses = sc;
        faculty = f;
        rooms = r;
        slots = t;
        qualifications = q;
        electiveBlocks = e;
        constraints = x;
    }

    public TimetableSnapshotResponse build(String institutionId) {
        return build(institutionId, null, null);
    }

    public TimetableSnapshotResponse build(String institutionId, String programId, Integer semester) {
        var inst = (institutionId == null || institutionId.isBlank()
                ? institutions.findAll().stream().findFirst()
                : institutions.findById(institutionId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Configure an institution before generating a timetable."));
        Set<String> departmentIds = departments.findAll().stream()
                .filter(d -> inst.getId().equals(d.getInstitutionId()))
                .map(DepartmentEntity::getId).collect(java.util.stream.Collectors.toSet());
        Set<String> programIds = programs.findAll().stream()
                .filter(p -> departmentIds.contains(p.getDepartmentId()))
                .map(ProgramEntity::getId).collect(java.util.stream.Collectors.toSet());
        if (semester != null && (semester < 1 || semester > 8)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a semester from 1 through 8.");
        }
        if (programId != null && !programIds.contains(programId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected program does not belong to the selected institution.");
        }
        List<SectionEntity> institutionSections = sections.findAll().stream()
                .filter(s -> programIds.contains(s.getProgramId()))
                .filter(s -> programId == null || programId.equals(s.getProgramId()))
                .filter(s -> semester == null || semester.equals(s.getSemester())).toList();
        Set<String> sectionIds = institutionSections.stream().map(SectionEntity::getId)
                .collect(java.util.stream.Collectors.toSet());
        List<SectionCourseEntity> scopedSectionCourses = sectionCourses.findAll().stream()
                .filter(s -> sectionIds.contains(s.getSectionId())).toList();
        Set<String> assignedCourseIds = scopedSectionCourses.stream().map(SectionCourseEntity::getCourseId)
                .collect(java.util.stream.Collectors.toSet());
        List<CourseEntity> institutionCourses = courses.findAll().stream()
                .filter(c -> departmentIds.contains(c.getDepartmentId())).toList();
        if (programId != null || semester != null) {
            institutionCourses = institutionCourses.stream()
                    .filter(course -> assignedCourseIds.contains(course.getId())).toList();
        }
        Set<String> courseIds = institutionCourses.stream().map(CourseEntity::getId)
                .collect(java.util.stream.Collectors.toSet());
        if (programId != null && institutionSections.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No eligible student sections exist for the selected program and semester.");
        }
        List<FacultyEntity> institutionFaculty = faculty.findAll().stream()
                .filter(f -> inst.getId().equals(f.getInstitutionId())).toList();
        List<FacultyQualificationEntity> relevantQualifications = qualifications.findAll().stream()
                .filter(q -> courseIds.contains(q.getCourseId())).toList();
        Set<String> qualifiedFacultyIds = relevantQualifications.stream().map(FacultyQualificationEntity::getFacultyId)
                .collect(java.util.stream.Collectors.toSet());
        Set<String> facultyIds = institutionFaculty.stream()
                .filter(f -> (programId == null && semester == null) || qualifiedFacultyIds.contains(f.getId()))
                .map(FacultyEntity::getId).collect(java.util.stream.Collectors.toSet());
        List<TimeSlotEntity> institutionSlots = slots.findAll().stream()
                .filter(t -> inst.getId().equals(t.getInstitutionId()))
                .filter(t -> programId == null && semester == null
                        || institutionSections.stream().anyMatch(section -> section.getShift().equals(t.getShift())))
                .toList();
        Set<String> slotIds = institutionSlots.stream().map(TimeSlotEntity::getId)
                .collect(java.util.stream.Collectors.toSet());

        List<Section> sectionRows = institutionSections.stream()
                .map(s -> new Section(s.getId(), s.getStrength(), s.getBatchCount(), s.getShift())).toList();
        List<Course> courseRows = institutionCourses.stream()
                .map(c -> new Course(c.getId(), c.getSessionsPerWeek() == null ? 0 : c.getSessionsPerWeek(),
                        Boolean.TRUE.equals(c.getLabRequired()), Boolean.TRUE.equals(c.getIsElective()))).toList();
        List<SectionCourse> sectionCourseRows = scopedSectionCourses.stream()
                .filter(s -> sectionIds.contains(s.getSectionId()) && courseIds.contains(s.getCourseId()))
                .map(s -> new SectionCourse(s.getSectionId(), s.getCourseId(), s.getSessionsPerWeek())).toList();
        List<Faculty> facultyRows = institutionFaculty.stream().map(f -> new Faculty(f.getId(), f.getMaxWeeklyLoad())).toList();
        List<Room> roomRows = rooms.findAll().stream().filter(r -> inst.getId().equals(r.getInstitutionId()))
                .map(r -> new Room(r.getId(), r.getRoomType(), r.getCapacity())).toList();
        List<TimeSlot> timeSlotRows = institutionSlots.stream()
                .sorted(Comparator.comparing(TimeSlotEntity::getDayOfWeek).thenComparing(TimeSlotEntity::getPeriod))
                .map(t -> new TimeSlot(t.getId(), t.getDayOfWeek(), t.getPeriod(), t.getShift())).toList();
        List<Qualification> qualificationRows = relevantQualifications.stream()
                .filter(q -> facultyIds.contains(q.getFacultyId()) && courseIds.contains(q.getCourseId()))
                .map(q -> new Qualification(q.getFacultyId(), q.getCourseId())).toList();
        List<String> electiveBlockIds = electiveBlocks.findAll().stream()
                .map(ElectiveSlotBlockEntity::getTimeSlotId).filter(slotIds::contains).toList();
        double gapWeight = 10;
        double spreadWeight = 5;
        double loadWeight = 5;
        for (SchedulingConstraintEntity c : constraints.findAll().stream()
                .filter(c -> inst.getId().equals(c.getInstitutionId())).toList()) {
            Object v = c.getValue() == null ? null : c.getValue().get("value");
            if (v instanceof Number n) {
                if ("gap_weight".equals(c.getKey())) gapWeight = n.doubleValue();
                else if ("day_spread_weight".equals(c.getKey())) spreadWeight = n.doubleValue();
                else if ("load_balance_weight".equals(c.getKey())) loadWeight = n.doubleValue();
            }
        }
        return new TimetableSnapshotResponse(inst.getId(), sectionRows, courseRows, sectionCourseRows,
                facultyRows, roomRows, timeSlotRows, qualificationRows, electiveBlockIds,
                new Weights(gapWeight, spreadWeight, loadWeight), 60);
    }

    public TimetableSnapshotResponse build() {
        return build(null);
    }
}
