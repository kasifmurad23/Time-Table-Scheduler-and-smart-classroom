package com.tssc.backend;

import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import com.tssc.backend.service.AdminEntityService;
import com.tssc.backend.service.SubstitutionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SubstitutionWorkflowIntegrationTest {
    @Autowired private SubstitutionService substitutions;
    @Autowired private AdminEntityService adminEntities;
    @Autowired private InstitutionRepository institutions;
    @Autowired private DepartmentRepository departments;
    @Autowired private ProgramRepository programs;
    @Autowired private SectionRepository sections;
    @Autowired private CourseRepository courses;
    @Autowired private FacultyRepository faculty;
    @Autowired private FacultyQualificationRepository qualifications;
    @Autowired private RoomRepository rooms;
    @Autowired private TimeSlotRepository slots;
    @Autowired private TimetableVersionRepository versions;
    @Autowired private TimetableEntryRepository entries;
    @Autowired private SubstitutionRequestRepository requests;
    @Autowired private SubstitutionCandidateRepository candidates;

    @Test
    void rejectsWrongWeekdayWithoutPersistingARequest() {
        Fixture fixture = fixture();
        long countBefore = requests.count();

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> substitutions.create(fixture.requesterId(), fixture.entryId(),
                        fixture.lectureDate().plusDays(1), "Conference"));

        assertEquals(400, error.getStatusCode().value());
        assertTrue(error.getReason().contains("scheduled weekday"));
        assertEquals(countBefore, requests.count());
    }

    @Test
    void eligibleCandidateAcceptanceIsPersistedAndAssigned() {
        Fixture fixture = fixture();

        var created = substitutions.create(fixture.requesterId(), fixture.entryId(),
                fixture.lectureDate(), "Conference");
        var result = substitutions.respond(fixture.substituteId(), created.id(), "accepted");

        SubstitutionRequestEntity saved = requests.findById(created.id()).orElseThrow();
        assertEquals("assigned", result.status());
        assertEquals(fixture.substituteId(), saved.getAssignedFacultyId());
        assertEquals("faculty_acceptance", saved.getAssignmentSource());
        assertEquals(fixture.lectureDate(), saved.getLectureDate());
        assertNotNull(saved.getAssignedAt());
    }

    @Test
    void expiredUnacceptedRequestCanBeForceAssignedByAdminWithAuditFields() {
        Fixture fixture = fixture();
        var created = substitutions.create(fixture.requesterId(), fixture.entryId(),
                fixture.lectureDate(), "Conference");
        SubstitutionRequestEntity request = requests.findById(created.id()).orElseThrow();
        request.setDeadline(LocalDateTime.now().minusMinutes(1));
        requests.save(request);

        assertEquals(1, substitutions.sweep());
        assertEquals("pending_admin", requests.findById(created.id()).map(SubstitutionRequestEntity::isAdminInterventionRequired)
                .map(pending -> pending ? "pending_admin" : "unfilled").orElseThrow());

        String adminUserId = "admin-" + java.util.UUID.randomUUID();
        var assigned = substitutions.forceAssign(created.id(), fixture.substituteId(), adminUserId);
        SubstitutionRequestEntity saved = requests.findById(created.id()).orElseThrow();

        assertEquals("assigned", assigned.status());
        assertEquals(fixture.substituteId(), saved.getAssignedFacultyId());
        assertEquals(adminUserId, saved.getAssignedByUserId());
        assertEquals("admin_force", saved.getAssignmentSource());
        assertFalse(saved.isAdminInterventionRequired());
    }

    @Test
    void adminQueueShowsFreshEligibleCandidatesAndWeeklyLoad() {
        Fixture fixture = fixture();
        var created = substitutions.create(fixture.requesterId(), fixture.entryId(),
                fixture.lectureDate(), "Conference");
        SubstitutionRequestEntity request = requests.findById(created.id()).orElseThrow();
        request.setDeadline(LocalDateTime.now().minusMinutes(1));
        requests.save(request);
        substitutions.sweep();

        var adminRequest = substitutions.adminRequests().stream()
                .filter(row -> row.id().equals(created.id()))
                .findFirst().orElseThrow();
        var candidate = adminRequest.candidates().stream()
                .filter(row -> row.facultyId().equals(fixture.substituteId()))
                .findFirst().orElseThrow();

        assertTrue(candidate.currentlyEligible());
        assertEquals(2, candidate.priority());
        assertEquals(0, candidate.weeklyLoad());
    }

    @Test
    void explicitSubstituteEligibilityAddsP3Candidate() {
        Fixture fixture = fixture();
        TimetableEntryEntity target = entries.findById(fixture.entryId()).orElseThrow();
        TimetableVersionEntity version = versions.findById(target.getVersionId()).orElseThrow();
        FacultyEntity p3Faculty = saveFaculty(version.getInstitutionId(), "P3 substitute");
        adminEntities.create(AdminEntityService.Resource.SUBSTITUTION_ELIGIBILITY,
                Map.of("faculty_id", p3Faculty.getId(), "course_id", target.getCourseId()));

        var created = substitutions.create(fixture.requesterId(), fixture.entryId(),
                fixture.lectureDate(), "Conference");
        var candidate = candidates.findByRequestId(created.id()).stream()
                .filter(row -> row.getFacultyId().equals(p3Faculty.getId()))
                .findFirst().orElseThrow();

        assertEquals(3, candidate.getPriority());
    }

    private Fixture fixture() {
        InstitutionEntity institution = new InstitutionEntity();
        institution.setName("Substitution test institution");
        institution.setCreatedAt(LocalDateTime.now());
        institution = institutions.save(institution);

        DepartmentEntity department = new DepartmentEntity();
        department.setInstitutionId(institution.getId());
        department.setName("Substitution test department");
        department.setCreatedAt(LocalDateTime.now());
        department = departments.save(department);

        ProgramEntity program = new ProgramEntity();
        program.setDepartmentId(department.getId());
        program.setName("Substitution test program");
        program.setCreatedAt(LocalDateTime.now());
        program = programs.save(program);

        SectionEntity section = new SectionEntity();
        section.setProgramId(program.getId());
        section.setName("Substitution test section");
        section.setCode("SUB-" + section.getId().substring(0, 8));
        section.setPasskeyHash("test-hash");
        section.setSemester(1);
        section.setStrength(20);
        section.setBatchCount(1);
        section.setCreatedAt(LocalDateTime.now());
        section = sections.save(section);

        CourseEntity course = new CourseEntity();
        course.setDepartmentId(department.getId());
        course.setCode("SUB-" + course.getId().substring(0, 8));
        course.setName("Substitution test course");
        course.setCredits(3);
        course.setSessionsPerWeek(1);
        course.setLabRequired(false);
        course.setIsElective(false);
        course.setCreatedAt(LocalDateTime.now());
        course = courses.save(course);

        FacultyEntity requester = saveFaculty(institution.getId(), "Requester");
        FacultyEntity substitute = saveFaculty(institution.getId(), "Substitute");
        FacultyQualificationEntity qualification = new FacultyQualificationEntity();
        qualification.setFacultyId(substitute.getId());
        qualification.setCourseId(course.getId());
        qualifications.save(qualification);

        RoomEntity room = new RoomEntity();
        room.setInstitutionId(institution.getId());
        room.setName("Substitution test room");
        room.setRoomType("classroom");
        room.setCapacity(30);
        room.setEquipmentTags(List.of());
        room = rooms.save(room);

        TimeSlotEntity slot = new TimeSlotEntity();
        slot.setInstitutionId(institution.getId());
        slot.setDayOfWeek(DayOfWeek.MONDAY.getValue());
        slot.setPeriod(1);
        slot.setStartsAt(LocalTime.of(9, 0));
        slot.setEndsAt(LocalTime.of(10, 0));
        slot = slots.save(slot);

        TimetableVersionEntity version = new TimetableVersionEntity();
        version.setInstitutionId(institution.getId());
        version.setStatus("published");
        version.setCreatedAt(LocalDateTime.now());
        version.setPublishedAt(LocalDateTime.now());
        version = versions.save(version);

        TimetableEntryEntity entry = new TimetableEntryEntity();
        entry.setVersionId(version.getId());
        entry.setSectionId(section.getId());
        entry.setCourseId(course.getId());
        entry.setFacultyId(requester.getId());
        entry.setRoomId(room.getId());
        entry.setTimeSlotId(slot.getId());
        entry.setIsElective(false);
        entry = entries.save(entry);

        LocalDate lectureDate = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        return new Fixture(requester.getId(), substitute.getId(), entry.getId(), lectureDate);
    }

    private FacultyEntity saveFaculty(String institutionId, String name) {
        FacultyEntity entity = new FacultyEntity();
        entity.setInstitutionId(institutionId);
        entity.setName(name);
        entity.setEmail(name.toLowerCase() + "-" + entity.getId() + "@example.test");
        entity.setMaxWeeklyLoad(10);
        entity.setCreatedAt(LocalDateTime.now());
        return faculty.save(entity);
    }

    private record Fixture(String requesterId, String substituteId, String entryId, LocalDate lectureDate) {
    }
}
