package com.tssc.backend.service;

import com.tssc.backend.dto.ApiDtos;
import com.tssc.backend.entity.ElectiveSlotBlockEntity;
import com.tssc.backend.entity.SchedulingConstraintEntity;
import com.tssc.backend.entity.TimeSlotEntity;
import com.tssc.backend.repository.*;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.NoSuchElementException;

@Service
public class TimetableSnapshotService {
    private final InstitutionRepository institutions;
    private final SectionRepository sections;
    private final CourseRepository courses;
    private final SectionCourseRepository sectionCourses;
    private final FacultyRepository faculty;
    private final RoomRepository rooms;
    private final TimeSlotRepository slots;
    private final FacultyQualificationRepository qualifications;
    private final ElectiveSlotBlockRepository electiveBlocks;
    private final SchedulingConstraintRepository constraints;

    public TimetableSnapshotService(InstitutionRepository i, SectionRepository s, CourseRepository c, SectionCourseRepository sc, FacultyRepository f, RoomRepository r, TimeSlotRepository t, FacultyQualificationRepository q, ElectiveSlotBlockRepository e, SchedulingConstraintRepository x) {
        institutions = i;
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

    public ApiDtos.GenerateRequest build() {
        var inst = institutions.findAll().stream().findFirst().orElseThrow(() -> new NoSuchElementException("No institution configured"));
        ApiDtos.GenerateRequest out = new ApiDtos.GenerateRequest();
        out.setInstitutionId(inst.getId());
        out.setSections(sections.findAll().stream().map(s -> new ApiDtos.Section(s.getId(), s.getStrength(), s.getBatchCount())).toList());
        out.setCourses(courses.findAll().stream().map(c -> new ApiDtos.Course(c.getId(), c.getSessionsPerWeek(), Boolean.TRUE.equals(c.getLabRequired()), Boolean.TRUE.equals(c.getIsElective()))).toList());
        out.setSectionCourses(sectionCourses.findAll().stream().map(s -> new ApiDtos.SectionCourse(s.getSectionId(), s.getCourseId(), s.getSessionsPerWeek())).toList());
        out.setFaculty(faculty.findAll().stream().map(f -> new ApiDtos.Faculty(f.getId(), f.getMaxWeeklyLoad())).toList());
        out.setRooms(rooms.findAll().stream().map(r -> new ApiDtos.Room(r.getId(), r.getRoomType(), r.getCapacity())).toList());
        out.setTimeSlots(slots.findAll().stream().sorted(Comparator.comparing(TimeSlotEntity::getDayOfWeek).thenComparing(TimeSlotEntity::getPeriod)).map(t -> new ApiDtos.TimeSlot(t.getId(), t.getDayOfWeek(), t.getPeriod())).toList());
        out.setQualifications(qualifications.findAll().stream().map(q -> new ApiDtos.Qualification(q.getFacultyId(), q.getCourseId())).toList());
        out.setElectiveBlocks(electiveBlocks.findAll().stream().map(ElectiveSlotBlockEntity::getTimeSlotId).toList());
        ApiDtos.Weights w = new ApiDtos.Weights(10, 5, 5);
        for (SchedulingConstraintEntity c : constraints.findAll()) {
            Object v = c.getValue() == null ? null : c.getValue().get("value");
            if (v instanceof Number n) {
                if ("gap_weight".equals(c.getKey())) w.setGap(n.doubleValue());
                else if ("day_spread_weight".equals(c.getKey())) w.setSpread(n.doubleValue());
                else if ("load_balance_weight".equals(c.getKey())) w.setLoad(n.doubleValue());
            }
        }
        out.setWeights(w);
        return out;
    }
}
