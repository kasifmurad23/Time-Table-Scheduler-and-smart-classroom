package com.tssc.backend.service;

import com.tssc.backend.dto.response.CampusDemoDashboardResponse;
import com.tssc.backend.dto.response.CampusDemoDashboardResponse.ProgramSemesterCourses;
import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CampusDemoDashboardService {
    public static final String DATASET_KEY = "SVVV_CAMPUS_TEST";

    private final CampusDemoSeedRecordRepository seedRecords;
    private final InstitutionRepository institutions;
    private final DepartmentRepository departments;
    private final ProgramRepository programs;
    private final AcademicSchemeRepository schemes;
    private final CourseRepository courses;
    private final CourseOfferingRepository offerings;
    private final FacultyRepository faculty;
    private final FacultyQualificationRepository qualifications;
    private final SectionRepository sections;
    private final StudentBatchRepository batches;
    private final RoomRepository rooms;
    private final TimeSlotRepository slots;
    private final SchedulingConstraintRepository constraints;

    public CampusDemoDashboardService(CampusDemoSeedRecordRepository seedRecords,
                                      InstitutionRepository institutions,
                                      DepartmentRepository departments,
                                      ProgramRepository programs,
                                      AcademicSchemeRepository schemes,
                                      CourseRepository courses,
                                      CourseOfferingRepository offerings,
                                      FacultyRepository faculty,
                                      FacultyQualificationRepository qualifications,
                                      SectionRepository sections,
                                      StudentBatchRepository batches,
                                      RoomRepository rooms,
                                      TimeSlotRepository slots,
                                      SchedulingConstraintRepository constraints) {
        this.seedRecords = seedRecords;
        this.institutions = institutions;
        this.departments = departments;
        this.programs = programs;
        this.schemes = schemes;
        this.courses = courses;
        this.offerings = offerings;
        this.faculty = faculty;
        this.qualifications = qualifications;
        this.sections = sections;
        this.batches = batches;
        this.rooms = rooms;
        this.slots = slots;
        this.constraints = constraints;
    }

    @Transactional(readOnly = true)
    public CampusDemoDashboardResponse getReport() {
        Map<String, Set<String>> ids = seedRecords.findAll().stream()
                .filter(row -> DATASET_KEY.equals(row.getDatasetKey()))
                .collect(Collectors.groupingBy(CampusDemoSeedRecordEntity::getEntityType,
                        Collectors.mapping(CampusDemoSeedRecordEntity::getEntityId, Collectors.toSet())));
        Set<String> institutionIds = ids.getOrDefault("institution", Set.of());
        Set<String> departmentIds = ids.getOrDefault("department", Set.of());
        Set<String> programIds = ids.getOrDefault("program", Set.of());
        Set<String> schemeIds = ids.getOrDefault("academic_scheme", Set.of());
        Set<String> courseIds = ids.getOrDefault("course", Set.of());
        Set<String> offeringIds = ids.getOrDefault("course_offering", Set.of());
        Set<String> facultyIds = ids.getOrDefault("faculty", Set.of());
        Set<String> qualificationIds = ids.getOrDefault("faculty_qualification", Set.of());
        Set<String> sectionIds = ids.getOrDefault("section", Set.of());
        Set<String> batchIds = ids.getOrDefault("student_batch", Set.of());
        Set<String> roomIds = ids.getOrDefault("room", Set.of());
        Set<String> slotIds = ids.getOrDefault("time_slot", Set.of());
        Set<String> constraintIds = ids.getOrDefault("constraint", Set.of());

        Map<String, InstitutionEntity> institutionById = index(institutions.findAll(), InstitutionEntity::getId);
        Map<String, DepartmentEntity> departmentById = index(departments.findAll(), DepartmentEntity::getId);
        Map<String, ProgramEntity> programById = index(programs.findAll(), ProgramEntity::getId);
        Map<String, AcademicSchemeEntity> schemeById = index(schemes.findAll(), AcademicSchemeEntity::getId);
        Map<String, CourseEntity> courseById = index(courses.findAll(), CourseEntity::getId);

        List<CourseOfferingEntity> seededOfferings = offerings.findAll().stream()
                .filter(offering -> offeringIds.contains(offering.getId())).toList();
        Map<String, List<CourseOfferingEntity>> groups = seededOfferings.stream()
                .filter(offering -> schemeById.containsKey(offering.getAcademicSchemeId()))
                .collect(Collectors.groupingBy(offering -> offering.getAcademicSchemeId() + "\u0000"
                        + offering.getSemester(), TreeMap::new, Collectors.toList()));
        List<ProgramSemesterCourses> bySemester = new ArrayList<>();
        for (List<CourseOfferingEntity> group : groups.values()) {
            CourseOfferingEntity first = group.get(0);
            AcademicSchemeEntity scheme = schemeById.get(first.getAcademicSchemeId());
            ProgramEntity program = programById.get(scheme.getProgramId());
            DepartmentEntity department = program == null ? null : departmentById.get(program.getDepartmentId());
            InstitutionEntity institution = department == null ? null : institutionById.get(department.getInstitutionId());
            bySemester.add(new ProgramSemesterCourses(
                    institution == null ? "—" : institution.getName(),
                    department == null ? "—" : department.getName(),
                    program == null ? "—" : program.getName(),
                    scheme.getSchemeYear(),
                    first.getSemester(),
                    group.size(),
                    countStatus(group, "OFFICIAL_VERIFIED"),
                    countStatus(group, "PARTIALLY_VERIFIED"),
                    countStatus(group, "UNVERIFIED"),
                    countStatus(group, "DEMO_ONLY")));
        }
        bySemester.sort(Comparator.comparing(ProgramSemesterCourses::institution)
                .thenComparing(ProgramSemesterCourses::department)
                .thenComparing(ProgramSemesterCourses::program)
                .thenComparing(ProgramSemesterCourses::schemeYear)
                .thenComparingInt(ProgramSemesterCourses::semester));

        List<SectionEntity> seededSections = sections.findAll().stream()
                .filter(section -> sectionIds.contains(section.getId())).toList();
        List<RoomEntity> seededRooms = rooms.findAll().stream().filter(room -> roomIds.contains(room.getId())).toList();
        List<TimeSlotEntity> seededSlots = slots.findAll().stream().filter(slot -> slotIds.contains(slot.getId())).toList();
        Set<Integer> semesterNumbers = seededOfferings.stream().map(CourseOfferingEntity::getSemester)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        return new CampusDemoDashboardResponse(
                DATASET_KEY,
                existingCount(institutionIds, institutionById.keySet()),
                existingCount(departmentIds, departmentById.keySet()),
                existingCount(programIds, programById.keySet()),
                existingCount(schemeIds, schemeById.keySet()),
                semesterNumbers.size(),
                groups.size(),
                existingCount(courseIds, courseById.keySet()),
                seededOfferings.size(),
                existingCount(facultyIds, index(faculty.findAll(), FacultyEntity::getId).keySet()),
                existingCount(qualificationIds, qualifications.findAll().stream()
                        .map(FacultyQualificationEntity::getId).collect(Collectors.toSet())),
                seededSections.size(),
                seededSections.stream().mapToLong(section -> section.getStrength() == null ? 0 : section.getStrength()).sum(),
                existingCount(batchIds, index(batches.findAll(), StudentBatchEntity::getId).keySet()),
                seededRooms.stream().filter(room -> "classroom".equalsIgnoreCase(room.getRoomType())
                        || "seminar".equalsIgnoreCase(room.getRoomType())).count(),
                seededRooms.stream().filter(room -> "lab".equalsIgnoreCase(room.getRoomType())).count(),
                seededSlots.stream().filter(slot -> "FIRST".equalsIgnoreCase(slot.getShift())).count(),
                seededSlots.stream().filter(slot -> "SECOND".equalsIgnoreCase(slot.getShift())).count(),
                existingCount(constraintIds, index(constraints.findAll(), SchedulingConstraintEntity::getId).keySet()),
                ids.values().stream().mapToLong(Set::size).sum(),
                List.copyOf(bySemester));
    }

    private static <T> Map<String, T> index(List<T> rows, Function<T, String> id) {
        return rows.stream().collect(Collectors.toMap(id, Function.identity(), (first, ignored) -> first));
    }

    private static long existingCount(Set<String> expected, Set<String> actual) {
        return expected.stream().filter(actual::contains).count();
    }

    private static long countStatus(List<CourseOfferingEntity> offerings, String status) {
        return offerings.stream().filter(offering -> status.equals(offering.getVerificationStatus())).count();
    }
}
