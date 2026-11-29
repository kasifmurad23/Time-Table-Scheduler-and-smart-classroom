package com.tssc.backend;

import com.tssc.backend.dto.request.ApiDtos;
import com.tssc.backend.dto.request.CreateTimetableVersionRequest;
import com.tssc.backend.dto.request.TimetableEntryRequest;
import com.tssc.backend.repository.DepartmentRepository;
import com.tssc.backend.repository.CampusDemoSeedRecordRepository;
import com.tssc.backend.repository.FacultyRepository;
import com.tssc.backend.repository.InstitutionRepository;
import com.tssc.backend.repository.ProgramRepository;
import com.tssc.backend.repository.TimetableEntryRepository;
import com.tssc.backend.service.TimetableService;
import com.tssc.backend.service.TimetableSnapshotService;
import com.tssc.backend.solver.TimetableSolver;
import com.tssc.backend.service.CampusDemoDashboardService;
import com.tssc.backend.seeder.CampusDemoSeeder;
import com.tssc.backend.seeder.SeedPreview;
import com.tssc.backend.seeder.SeedReport;
import com.tssc.backend.dto.response.GenerateResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CampusDemoSeederIntegrationTest {
    @Autowired
    private CampusDemoSeeder seeder;
    @Autowired
    private FacultyRepository facultyRepository;
    @Autowired
    private CampusDemoSeedRecordRepository seedRecordRepository;
    @Autowired
    private CampusDemoDashboardService dashboardService;
    @Autowired
    private InstitutionRepository institutionRepository;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private ProgramRepository programRepository;
    @Autowired
    private TimetableSnapshotService snapshotService;
    @Autowired
    private TimetableSolver timetableSolver;
    @Autowired
    private TimetableService timetableService;
    @Autowired
    private TimetableEntryRepository timetableEntryRepository;

    @Test
    void seedIsIdempotentAndCreatesPersistableProgramSchedule() {
        SeedPreview preview = seeder.preview();
        assertEquals(3, preview.expectedRecords().get("INSTITUTION"));
        assertEquals(7, preview.expectedRecords().get("DEPARTMENT"));
        assertEquals(14, preview.expectedRecords().get("PROGRAM"));
        assertEquals(60, preview.expectedRecords().get("FACULTY"));

        SeedReport firstRun = seeder.seed();
        long provenanceAfterFirstRun = seedRecordRepository.count();
        var program = programRepository.findAll().stream()
                .filter(row -> "B.Tech. Computer Science and Engineering".equals(row.getName()))
                .findFirst().orElseThrow();
        var department = departmentRepository.findById(program.getDepartmentId()).orElseThrow();
        var institution = institutionRepository.findById(department.getInstitutionId()).orElseThrow();
        var snapshot = snapshotService.build(institution.getId(), program.getId(), 1);
        ApiDtos.GenerateRequest request = new ApiDtos.GenerateRequest();
        request.setInstitutionId(snapshot.institutionId());
        request.setSections(snapshot.sections().stream().map(row ->
                new ApiDtos.Section(row.id(), row.strength(), row.batchCount(), row.shift())).toList());
        request.setCourses(snapshot.courses().stream().map(row ->
                new ApiDtos.Course(row.id(), row.sessionsPerWeek(), row.labRequired(), row.isElective())).toList());
        request.setSectionCourses(snapshot.sectionCourses().stream().map(row ->
                new ApiDtos.SectionCourse(row.sectionId(), row.courseId(), row.sessionsPerWeek())).toList());
        request.setFaculty(snapshot.faculty().stream().map(row ->
                new ApiDtos.Faculty(row.id(), row.maxWeeklyLoad())).toList());
        request.setRooms(snapshot.rooms().stream().map(row ->
                new ApiDtos.Room(row.id(), row.roomType(), row.capacity())).toList());
        request.setTimeSlots(snapshot.timeSlots().stream().map(row ->
                new ApiDtos.TimeSlot(row.id(), row.dayOfWeek(), row.period(), row.shift())).toList());
        request.setQualifications(snapshot.qualifications().stream().map(row ->
                new ApiDtos.Qualification(row.facultyId(), row.courseId())).toList());
        request.setElectiveBlocks(snapshot.electiveBlocks());
        request.setWeights(new ApiDtos.Weights(snapshot.weights().gap(), snapshot.weights().spread(), snapshot.weights().load()));
        request.setTimeLimitSeconds(10);
        GenerateResponse solution = timetableSolver.solve(request);
        assertEquals("ok", solution.status(), solution.message());
        assertTrue(!solution.entries().isEmpty());
        var persisted = timetableService.createGenerated(
                new CreateTimetableVersionRequest(institution.getId(), solution.violations()),
                solution.entries().stream().map(entry -> new TimetableEntryRequest(entry.sectionId(), entry.courseId(),
                        entry.facultyId(), entry.roomId(), entry.timeSlotId(), entry.isElective(), entry.batch())).toList(),
                null);
        assertEquals(solution.entries().size(), timetableEntryRepository.findByVersionId(persisted.id()).size());

        SeedReport secondRun = seeder.seed();

        assertEquals(60, firstRun.created().get("FACULTY"));
        assertEquals(0, secondRun.createdTotal());
        assertEquals(provenanceAfterFirstRun, seedRecordRepository.count());
        assertTrue(secondRun.skippedTotal() > 0);

        Set<String> demoEmails = facultyRepository.findAll().stream()
                .map(entity -> entity.getEmail() == null ? "" : entity.getEmail().toLowerCase(Locale.ROOT))
                .filter(email -> email.endsWith("@demo.ts-sc.local"))
                .collect(Collectors.toSet());
        assertEquals(60, demoEmails.size());
        assertEquals(3, dashboardService.getReport().institutions());
        assertEquals(7, dashboardService.getReport().departments());
        assertEquals(14, dashboardService.getReport().programs());
        assertEquals(60, dashboardService.getReport().faculty());
    }
}
