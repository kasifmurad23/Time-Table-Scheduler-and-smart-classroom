package com.tssc.backend.seeder;

import com.tssc.backend.entity.*;
import com.tssc.backend.repository.*;
import com.tssc.backend.service.SectionCredentialService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class CampusDemoSeeder {
    private static final String SCHEME_YEAR = "2025-29";
    private static final List<String> VERIFICATION = List.of(
            "OFFICIAL_VERIFIED", "PARTIALLY_VERIFIED", "UNVERIFIED", "DEMO_ONLY");

    private final InstitutionRepository institutions;
    private final DepartmentRepository departments;
    private final ProgramRepository programs;
    private final AcademicSchemeRepository schemes;
    private final CourseRepository courses;
    private final CourseOfferingRepository offerings;
    private final StudentBatchRepository batches;
    private final FacultyRepository faculty;
    private final FacultyQualificationRepository qualifications;
    private final SectionRepository sections;
    private final SectionCourseRepository sectionCourses;
    private final RoomRepository rooms;
    private final TimeSlotRepository timeSlots;
    private final SchedulingConstraintRepository constraints;
    private final CampusDemoSeedRecordRepository seedRecords;
    private final SectionCredentialService sectionCredentials;

    private final Map<String, Integer> created = new LinkedHashMap<>();
    private final Map<String, Integer> skipped = new LinkedHashMap<>();

    public CampusDemoSeeder(InstitutionRepository institutions, DepartmentRepository departments,
                            ProgramRepository programs, AcademicSchemeRepository schemes,
                            CourseRepository courses, CourseOfferingRepository offerings,
                            StudentBatchRepository batches, FacultyRepository faculty,
                            FacultyQualificationRepository qualifications, SectionRepository sections,
                            SectionCourseRepository sectionCourses, RoomRepository rooms,
                            TimeSlotRepository timeSlots, SchedulingConstraintRepository constraints,
                            CampusDemoSeedRecordRepository seedRecords,
                            SectionCredentialService sectionCredentials) {
        this.institutions = institutions;
        this.departments = departments;
        this.programs = programs;
        this.schemes = schemes;
        this.courses = courses;
        this.offerings = offerings;
        this.batches = batches;
        this.faculty = faculty;
        this.qualifications = qualifications;
        this.sections = sections;
        this.sectionCourses = sectionCourses;
        this.rooms = rooms;
        this.timeSlots = timeSlots;
        this.constraints = constraints;
        this.seedRecords = seedRecords;
        this.sectionCredentials = sectionCredentials;
    }

    @Transactional(readOnly = true)
    public SeedPreview preview() {
        Map<String, String> departmentByProgram = new HashMap<>();
        CampusDemoCatalog.programs().forEach(program ->
                departmentByProgram.put(program.key(), program.departmentKey()));
        Map<String, List<String>> facultyNames = new HashMap<>();
        CampusDemoCatalog.faculty().forEach(spec -> facultyNames.put(spec.departmentKey(), spec.names()));

        Set<String> uniqueCourses = new HashSet<>();
        Set<String> uniqueQualifications = new HashSet<>();
        int offeringsCount = 0;
        int sectionAssignmentsPerSection = 0;
        int partialOfferings = 0;
        int demoOfferings = 0;
        for (CampusDemoCatalog.ProgramSpec program : CampusDemoCatalog.programs()) {
            String departmentKey = departmentByProgram.get(program.key());
            List<String> names = facultyNames.get(departmentKey);
            for (int semester = 1; semester <= 8; semester++) {
                for (CampusDemoCatalog.CourseSpec course : catalogCourses(program.key(), semester)) {
                    offeringsCount++;
                    if (!"ELECTIVE_OPTION".equals(course.category())) sectionAssignmentsPerSection++;
                    if ("PARTIALLY_VERIFIED".equals(course.verification())) partialOfferings++;
                    if ("DEMO_ONLY".equals(course.verification())) demoOfferings++;
                    String courseKey = departmentKey + ":" + course.code();
                    uniqueCourses.add(courseKey);
                    int offset = Math.floorMod(course.code().hashCode(), names.size());
                    for (int i = 0; i < Math.min(2, names.size()); i++) {
                        uniqueQualifications.add(departmentKey + ":" + courseKey + ":"
                                + names.get((offset + i) % names.size()));
                    }
                }
            }
        }

        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("INSTITUTION", 3);
        expected.put("DEPARTMENT", 7);
        expected.put("PROGRAM", 14);
        expected.put("ACADEMIC_SCHEME", 14);
        expected.put("COURSE", uniqueCourses.size());
        expected.put("COURSE_OFFERING", offeringsCount);
        expected.put("FACULTY", 60);
        expected.put("FACULTY_QUALIFICATION", uniqueQualifications.size());
        expected.put("STUDENT_BATCH", 56);
        expected.put("SECTION", 224);
        expected.put("SECTION_COURSE", sectionAssignmentsPerSection * 2);
        expected.put("ROOM", 30);
        expected.put("TIME_SLOT", 150);
        expected.put("CONSTRAINT", 9);

        Map<String, Integer> tracked = new HashMap<>();
        seedRecords.findAll().stream()
                .filter(row -> CampusDemoCatalog.DATASET.equals(row.getDatasetKey()))
                .forEach(row -> tracked.merge(row.getEntityType().toUpperCase(Locale.ROOT), 1, Integer::sum));
        Map<String, Integer> expectedToCreate = new LinkedHashMap<>();
        expected.forEach((type, count) ->
                expectedToCreate.put(type, Math.max(0, count - tracked.getOrDefault(type, 0))));
        return new SeedPreview(CampusDemoCatalog.DATASET, expected, tracked, expectedToCreate,
                partialOfferings, demoOfferings);
    }

    @Transactional
    public SeedReport seed() {
        created.clear();
        skipped.clear();
        validateCatalog();

        Map<String, InstitutionEntity> institutionsByKey = new LinkedHashMap<>();
        Map<String, DepartmentEntity> departmentsByKey = new LinkedHashMap<>();
        Map<String, ProgramEntity> programsByKey = new LinkedHashMap<>();
        Map<String, AcademicSchemeEntity> schemesByKey = new LinkedHashMap<>();
        Map<String, StudentBatchEntity> batchesByKey = new LinkedHashMap<>();
        Map<String, CourseEntity> coursesByNaturalKey = new LinkedHashMap<>();
        Map<String, List<FacultyEntity>> facultyByDepartment = new LinkedHashMap<>();

        seedInstitutions(institutionsByKey);
        seedDepartments(institutionsByKey, departmentsByKey);
        seedPrograms(departmentsByKey, programsByKey);
        seedFaculty(institutionsByKey, departmentsByKey, facultyByDepartment);
        seedCurriculum(programsByKey, departmentsByKey, schemesByKey, coursesByNaturalKey);
        seedBatches(schemesByKey, batchesByKey);
        seedSections(programsByKey, departmentsByKey, schemesByKey, batchesByKey,
                coursesByNaturalKey, facultyByDepartment);
        seedRooms(institutionsByKey);
        seedTimeSlots(institutionsByKey);
        seedConstraints(institutionsByKey);

        return new SeedReport(CampusDemoCatalog.DATASET, created, skipped);
    }

    private void validateCatalog() {
        if (CampusDemoCatalog.faculty().stream().mapToInt(spec -> spec.names().size()).sum() != 60)
            throw new IllegalStateException("Campus demo faculty catalog must contain exactly 60 fictional records.");
        Set<String> programKeys = new HashSet<>();
        for (CampusDemoCatalog.ProgramSpec spec : CampusDemoCatalog.programs()) {
            if (!programKeys.add(spec.key())) throw new IllegalStateException("Duplicate campus demo program key: " + spec.key());
        }
        for (CampusDemoCatalog.DepartmentSpec spec : CampusDemoCatalog.departments()) {
            if (CampusDemoCatalog.institutes().stream().noneMatch(i -> i.key().equals(spec.instituteKey())))
                throw new IllegalStateException("Unknown institute for campus demo department " + spec.key());
        }
        for (int year : CampusDemoCatalog.ADMISSION_YEARS) {
            if (year < 1900 || year > LocalDate.now().getYear() + 1)
                throw new IllegalStateException("Invalid campus demo admission year: " + year);
        }
    }

    private void seedInstitutions(Map<String, InstitutionEntity> out) {
        Map<String, InstitutionEntity> existingByName = index(institutions.findAll(), InstitutionEntity::getName);
        for (CampusDemoCatalog.InstituteSpec spec : CampusDemoCatalog.institutes()) {
            InstitutionEntity saved = save("INSTITUTION", spec.key(), "OFFICIAL_VERIFIED", spec.source(),
                    () -> existingByName.get(spec.name()), InstitutionEntity::new, entity -> {
                        entity.setName(spec.name());
                        entity.setCreatedAt(LocalDateTime.now());
                    }, institutions, existingByName, InstitutionEntity::getName, spec.name());
            out.put(spec.key(), saved);
        }
    }

    private void seedDepartments(Map<String, InstitutionEntity> institutionMap,
                                 Map<String, DepartmentEntity> out) {
        Map<String, DepartmentEntity> cache = new HashMap<>();
        for (DepartmentEntity entity : departments.findAll()) {
            cache.put(departmentKey(entity.getInstitutionId(), entity.getName()), entity);
        }
        for (CampusDemoCatalog.DepartmentSpec spec : CampusDemoCatalog.departments()) {
            InstitutionEntity institution = required(institutionMap, spec.instituteKey(), "institution");
            String key = departmentKey(institution.getId(), spec.name());
            DepartmentEntity saved = save("DEPARTMENT", spec.key(), "OFFICIAL_VERIFIED", spec.source(),
                    () -> cache.get(key), DepartmentEntity::new, entity -> {
                        entity.setInstitutionId(institution.getId());
                        entity.setName(spec.name());
                        entity.setCreatedAt(LocalDateTime.now());
                    }, departments, cache, DepartmentEntity::getId, key);
            out.put(spec.key(), saved);
        }
    }

    private void seedPrograms(Map<String, DepartmentEntity> departmentMap, Map<String, ProgramEntity> out) {
        Map<String, ProgramEntity> cache = new HashMap<>();
        for (ProgramEntity entity : programs.findAll()) {
            cache.put(departmentKey(entity.getDepartmentId(), entity.getName()), entity);
        }
        for (CampusDemoCatalog.ProgramSpec spec : CampusDemoCatalog.programs()) {
            DepartmentEntity department = required(departmentMap, spec.departmentKey(), "department");
            String naturalKey = departmentKey(department.getId(), spec.name());
            ProgramEntity saved = save("PROGRAM", spec.key(), spec.verified() ? "PARTIALLY_VERIFIED" : "DEMO_ONLY",
                    spec.source(), () -> cache.get(naturalKey), ProgramEntity::new, entity -> {
                        entity.setDepartmentId(department.getId());
                        entity.setName(spec.name());
                        entity.setCreatedAt(LocalDateTime.now());
                    }, programs, cache, ProgramEntity::getId, naturalKey);
            out.put(spec.key(), saved);
        }
    }

    private void seedFaculty(Map<String, InstitutionEntity> institutionMap,
                             Map<String, DepartmentEntity> departmentMap,
                             Map<String, List<FacultyEntity>> out) {
        Map<String, FacultyEntity> cache = new HashMap<>();
        Set<String> usedEmails = new HashSet<>();
        for (FacultyEntity entity : faculty.findAll()) {
            cache.put(facultyKey(entity.getDepartmentId(), entity.getName()), entity);
            if (entity.getEmail() != null) usedEmails.add(entity.getEmail().toLowerCase(Locale.ROOT));
        }
        for (CampusDemoCatalog.FacultySpec spec : CampusDemoCatalog.faculty()) {
            DepartmentEntity department = required(departmentMap, spec.departmentKey(), "department");
            InstitutionEntity institution = institutionMap.values().stream()
                    .filter(item -> item.getId().equals(department.getInstitutionId())).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Institution missing for department " + spec.departmentKey()));
            List<FacultyEntity> seeded = new ArrayList<>();
            for (String name : spec.names()) {
                String naturalKey = facultyKey(department.getId(), name);
                FacultyEntity saved = save("FACULTY", spec.departmentKey() + ":" + name, "DEMO_ONLY", null,
                        () -> cache.get(naturalKey), FacultyEntity::new, entity -> {
                            entity.setInstitutionId(institution.getId());
                            entity.setDepartmentId(department.getId());
                            entity.setName(name);
                            entity.setEmail(uniqueDemoEmail(name, usedEmails));
                            entity.setMaxWeeklyLoad(18);
                            entity.setCreatedAt(LocalDateTime.now());
                        }, faculty, cache, FacultyEntity::getId, naturalKey);
                seeded.add(saved);
            }
            out.put(spec.departmentKey(), seeded);
        }
    }

    private void seedCurriculum(Map<String, ProgramEntity> programMap,
                                Map<String, DepartmentEntity> departmentMap,
                                Map<String, AcademicSchemeEntity> schemeMap,
                                Map<String, CourseEntity> coursesByNaturalKey) {
        Map<String, AcademicSchemeEntity> schemeCache = new HashMap<>();
        for (AcademicSchemeEntity entity : schemes.findAll()) {
            schemeCache.put(entity.getProgramId() + ":" + entity.getSchemeYear(), entity);
        }
        Map<String, CourseEntity> courseCache = new HashMap<>();
        for (CourseEntity entity : courses.findAll()) {
            courseCache.put(courseKey(entity.getDepartmentId(), entity.getCode()), entity);
        }
        Map<String, CourseOfferingEntity> offeringCache = new HashMap<>();
        for (CourseOfferingEntity entity : offerings.findAll()) {
            offeringCache.put(offeringKey(entity.getAcademicSchemeId(), entity.getCourseId(), entity.getSemester()), entity);
        }

        for (CampusDemoCatalog.ProgramSpec programSpec : CampusDemoCatalog.programs()) {
            ProgramEntity program = required(programMap, programSpec.key(), "program");
            DepartmentEntity department = required(departmentMap, programSpec.departmentKey(), "department");
            String schemeNaturalKey = programSpec.key() + ":" + SCHEME_YEAR;
            boolean officialScheme = programSpec.key().equals("cse") || programSpec.key().equals("it")
                    || programSpec.key().equals("dais-ds");
            AcademicSchemeEntity scheme = save("ACADEMIC_SCHEME", schemeNaturalKey,
                    officialScheme ? "PARTIALLY_VERIFIED" : "DEMO_ONLY",
                    officialSourceFor(programSpec.key()), () -> schemeCache.get(program.getId() + ":" + SCHEME_YEAR),
                    AcademicSchemeEntity::new, entity -> {
                        entity.setProgramId(program.getId());
                        entity.setSchemeYear(SCHEME_YEAR);
                        entity.setTitle(officialScheme ? "2025-2029 curriculum; course identity partially verified"
                                : "2025-2029 demonstration curriculum; not an official published scheme");
                        entity.setSourceUrl(officialSourceFor(programSpec.key()));
                        entity.setVerificationStatus(officialScheme ? "PARTIALLY_VERIFIED" : "DEMO_ONLY");
                        entity.setCreatedAt(LocalDateTime.now());
                    }, schemes, schemeCache, AcademicSchemeEntity::getId, program.getId() + ":" + SCHEME_YEAR);
            schemeMap.put(programSpec.key(), scheme);

            for (int semester = 1; semester <= 8; semester++) {
                int currentSemester = semester;
                List<CampusDemoCatalog.CourseSpec> courseSpecs = catalogCourses(programSpec.key(), semester);
                if (courseSpecs.isEmpty()) continue;
                for (CampusDemoCatalog.CourseSpec courseSpec : courseSpecs) {
                    String naturalKey = courseKey(department.getId(), courseSpec.code());
                    CourseEntity course = save("COURSE", programSpec.departmentKey() + ":" + courseSpec.code(),
                            courseSpec.verification(), courseSpec.source(),
                            () -> courseCache.get(naturalKey), CourseEntity::new, entity -> {
                                entity.setDepartmentId(department.getId());
                                entity.setCode(courseSpec.code());
                                entity.setName(courseSpec.name());
                                entity.setCredits(null);
                                entity.setSessionsPerWeek(null);
                                entity.setLabRequired(courseSpec.lab());
                                entity.setIsElective("ELECTIVE_OPTION".equals(courseSpec.category()));
                                entity.setCreatedAt(LocalDateTime.now());
                            }, courses, courseCache, CourseEntity::getId, naturalKey);
                    coursesByNaturalKey.put(naturalKey, course);
                    String offeringNaturalKey = offeringKey(scheme.getId(), course.getId(), semester);
                    CourseOfferingEntity offering = save("COURSE_OFFERING", programSpec.key() + ":" + semester + ":" + courseSpec.code(),
                            courseSpec.verification(), courseSpec.source(),
                            () -> offeringCache.get(offeringNaturalKey), CourseOfferingEntity::new, entity -> {
                                entity.setAcademicSchemeId(scheme.getId());
                                entity.setCourseId(course.getId());
                                entity.setSemester(currentSemester);
                                entity.setCourseCategory(courseSpec.category());
                                entity.setCredits(null);
                                entity.setLectureHours(null);
                                entity.setTutorialHours(null);
                                entity.setPracticalHours(null);
                                entity.setWeeklySessions(null);
                                entity.setDeliveryType(courseSpec.lab() ? "PRACTICAL" : "THEORY");
                                entity.setLabRequired(courseSpec.lab());
                                entity.setSourceUrl(courseSpec.source());
                                entity.setVerificationStatus(courseSpec.verification());
                                entity.setCreatedAt(LocalDateTime.now());
                            }, offerings, offeringCache, CourseOfferingEntity::getId, offeringNaturalKey);
                }
            }
        }
    }

    private List<CampusDemoCatalog.CourseSpec> catalogCourses(String programKey, int semester) {
        if (programKey.equals("cse") || programKey.equals("it")) {
            List<CampusDemoCatalog.CourseSpec> specs = CampusDemoCatalog.cseItSemester(semester);
            return specs.isEmpty() ? CampusDemoCatalog.demoSemester(programKey, semester) : specs;
        }
        if (programKey.equals("dais-ds")) {
            List<CampusDemoCatalog.CourseSpec> specs = CampusDemoCatalog.daisDataScienceSemester(semester);
            return specs.isEmpty() ? CampusDemoCatalog.demoSemester(programKey, semester) : specs;
        }
        return CampusDemoCatalog.demoSemester(programKey, semester);
    }

    private String officialSourceFor(String programKey) {
        return switch (programKey) {
            case "cse" -> CampusDemoCatalog.SCHEME_CSE_S1;
            case "it" -> CampusDemoCatalog.SCHEME_CSE_S1;
            case "dais-ds" -> CampusDemoCatalog.SCHEME_DAIS_S1;
            default -> null;
        };
    }

    private void seedBatches(Map<String, AcademicSchemeEntity> schemeMap,
                             Map<String, StudentBatchEntity> out) {
        Map<String, StudentBatchEntity> cache = new HashMap<>();
        for (StudentBatchEntity entity : batches.findAll()) {
            cache.put(entity.getAcademicSchemeId() + ":" + entity.getAdmissionYear(), entity);
        }
        for (CampusDemoCatalog.ProgramSpec programSpec : CampusDemoCatalog.programs()) {
            AcademicSchemeEntity scheme = required(schemeMap, programSpec.key(), "academic scheme");
            for (int i = 0; i < CampusDemoCatalog.ADMISSION_YEARS.length; i++) {
                int year = CampusDemoCatalog.ADMISSION_YEARS[i];
                String cohort = CampusDemoCatalog.COHORTS[i];
                String naturalKey = scheme.getId() + ":" + year;
                StudentBatchEntity batch = save("STUDENT_BATCH", programSpec.key() + ":" + year,
                        "DEMO_ONLY", null, () -> cache.get(naturalKey), StudentBatchEntity::new, entity -> {
                            entity.setAcademicSchemeId(scheme.getId());
                            entity.setAdmissionYear(year);
                            entity.setLabel("DEMO_SEED " + cohort);
                            entity.setVerificationStatus("DEMO_ONLY");
                            entity.setCreatedAt(LocalDateTime.now());
                        }, batches, cache, StudentBatchEntity::getId, naturalKey);
                out.put(programSpec.key() + ":" + year, batch);
            }
        }
    }

    private void seedSections(Map<String, ProgramEntity> programMap,
                              Map<String, DepartmentEntity> departmentMap,
                              Map<String, AcademicSchemeEntity> schemeMap,
                              Map<String, StudentBatchEntity> batchMap,
                              Map<String, CourseEntity> courseMap,
                              Map<String, List<FacultyEntity>> facultyMap) {
        Map<String, SectionEntity> sectionCache = new HashMap<>();
        for (SectionEntity entity : sections.findAll()) {
            sectionCache.put(sectionNaturalKey(entity.getProgramId(), entity.getSemester(), entity.getName()), entity);
        }
        Map<String, SectionCourseEntity> sectionCourseCache = new HashMap<>();
        for (SectionCourseEntity entity : sectionCourses.findAll()) {
            sectionCourseCache.put(entity.getSectionId() + ":" + entity.getCourseId(), entity);
        }
        Map<String, FacultyQualificationEntity> qualificationRows = new HashMap<>();
        qualifications.findAll().forEach(row -> qualificationRows.put(row.getFacultyId() + ":" + row.getCourseId(), row));
        Set<String> configuredProgramKeys = new HashSet<>();

        for (CampusDemoCatalog.ProgramSpec programSpec : CampusDemoCatalog.programs()) {
            ProgramEntity program = required(programMap, programSpec.key(), "program");
            DepartmentEntity department = required(departmentMap, programSpec.departmentKey(), "department");
            AcademicSchemeEntity scheme = required(schemeMap, programSpec.key(), "academic scheme");
            List<FacultyEntity> departmentFaculty = required(facultyMap, programSpec.departmentKey(), "faculty");
            for (int semester = 1; semester <= 8; semester++) {
                int currentSemester = semester;
                int cohortIndex = Math.min(3, (semester - 1) / 2);
                int admissionYear = CampusDemoCatalog.ADMISSION_YEARS[3 - cohortIndex];
                StudentBatchEntity studentBatch = required(batchMap, programSpec.key() + ":" + admissionYear, "student batch");
                for (String sectionName : List.of("A", "B")) {
                    String sectionLabel = "Year " + ((currentSemester + 1) / 2) + " Section " + sectionName;
                    String naturalKey = sectionNaturalKey(program.getId(), currentSemester, sectionLabel);
                    String sectionSeedKey = programSpec.key() + ":" + currentSemester + ":" + sectionName;
                    boolean generatePasskey = !sectionCache.containsKey(naturalKey)
                            && seedRecords.findByDatasetKeyAndEntityTypeAndNaturalKey(
                            CampusDemoCatalog.DATASET, "SECTION", sectionSeedKey).isEmpty();
                    SectionEntity section = save("SECTION", sectionSeedKey,
                            "DEMO_ONLY", null, () -> sectionCache.get(naturalKey), SectionEntity::new, entity -> {
                                entity.setProgramId(program.getId());
                                entity.setName(sectionLabel);
                                entity.setCode("DEMO-" + programSpec.key().toUpperCase(Locale.ROOT) + "-S" + currentSemester + "-" + sectionName);
                                entity.setSemester(currentSemester);
                                entity.setStrength(sectionName.equals("A") ? 50 : 46);
                                entity.setBatchCount(2);
                                entity.setStudentBatchId(studentBatch.getId());
                                entity.setShift(currentSemester <= 4 ? "FIRST" : "SECOND");
                                entity.setAccessActive(true);
                                entity.setCreatedAt(LocalDateTime.now());
                            }, sections, sectionCache, SectionEntity::getId, naturalKey);
                    if (generatePasskey) {
                        sectionCredentials.create(section.getId());
                    }

                    for (CampusDemoCatalog.CourseSpec courseSpec : catalogCourses(programSpec.key(), semester)) {
                        String courseNaturalKey = courseKey(department.getId(), courseSpec.code());
                        CourseEntity course = courseMap.get(courseNaturalKey);
                        if (course == null) throw new IllegalStateException("Course missing for section assignment: " + courseNaturalKey);
                        if (configuredProgramKeys.add(programSpec.key() + ":" + semester + ":" + course.getId())) {
                            addQualificationIfMissing(departmentFaculty, course, qualificationRows);
                        }
                        if ("ELECTIVE_OPTION".equals(courseSpec.category())) continue;

                        String assignmentKey = section.getId() + ":" + course.getId();
                        save("SECTION_COURSE", programSpec.key() + ":" + semester + ":" + sectionName + ":" + courseSpec.code(),
                                "DEMO_ONLY", courseSpec.source(), () -> sectionCourseCache.get(assignmentKey),
                                SectionCourseEntity::new, entity -> {
                                    entity.setSectionId(section.getId());
                                    entity.setCourseId(course.getId());
                                    entity.setSessionsPerWeek(courseSpec.lab() ? 1 : 2);
                                    entity.setCreatedAt(LocalDateTime.now());
                                }, sectionCourses, sectionCourseCache, SectionCourseEntity::getId, assignmentKey);
                    }
                }
            }
        }
    }

    private void addQualificationIfMissing(List<FacultyEntity> candidates, CourseEntity course,
                                           Map<String, FacultyQualificationEntity> existing) {
        if (candidates.isEmpty()) throw new IllegalStateException("No faculty available for course " + course.getCode());
        int offset = Math.floorMod(course.getCode().hashCode(), candidates.size());
        for (int i = 0; i < Math.min(2, candidates.size()); i++) {
            FacultyEntity facultyMember = candidates.get((offset + i) % candidates.size());
            String key = facultyMember.getId() + ":" + course.getId();
            FacultyQualificationEntity qualification = existing.get(key);
            if (qualification == null) {
                qualification = new FacultyQualificationEntity();
                qualification.setFacultyId(facultyMember.getId());
                qualification.setCourseId(course.getId());
                qualification = qualifications.save(qualification);
                existing.put(key, qualification);
                increment(created, "FACULTY_QUALIFICATION");
            } else {
                increment(skipped, "FACULTY_QUALIFICATION");
            }
            saveQualificationProvenance(qualification, key);
            }
    }

    private void saveQualificationProvenance(FacultyQualificationEntity qualification, String naturalKey) {
        String type = "faculty_qualification";
        if (seedRecords.findByDatasetKeyAndEntityTypeAndNaturalKey(
                CampusDemoCatalog.DATASET, type, naturalKey).isPresent()) return;
        CampusDemoSeedRecordEntity record = new CampusDemoSeedRecordEntity();
        record.setDatasetKey(CampusDemoCatalog.DATASET);
        record.setEntityType(type);
        record.setNaturalKey(naturalKey);
        record.setEntityId(qualification.getId());
        record.setVerificationStatus("DEMO_ONLY");
        record.setSchemeYear(SCHEME_YEAR);
        record.setCreatedAt(LocalDateTime.now());
        seedRecords.save(record);
    }

    private void seedRooms(Map<String, InstitutionEntity> institutionMap) {
        Map<String, RoomEntity> cache = new HashMap<>();
        for (RoomEntity entity : rooms.findAll()) {
            cache.put(entity.getInstitutionId() + ":" + entity.getName(), entity);
        }
        for (CampusDemoCatalog.InstituteSpec institute : CampusDemoCatalog.institutes()) {
            InstitutionEntity institution = required(institutionMap, institute.key(), "institution");
            for (int index = 1; index <= 6; index++) {
                String name = "DEMO-" + institute.key().toUpperCase(Locale.ROOT) + "-CR-" + String.format("%02d", index);
                String naturalKey = institution.getId() + ":" + name;
                save("ROOM", institute.key() + ":" + name, "DEMO_ONLY", null, () -> cache.get(naturalKey),
                        RoomEntity::new, room -> {
                            room.setInstitutionId(institution.getId());
                            room.setName(name);
                            room.setRoomType("classroom");
                            room.setCapacity(70);
                            room.setEquipmentTags(List.of("DEMO_SEED", "PROJECTOR"));
                        }, rooms, cache, RoomEntity::getId, naturalKey);
            }
            for (int index = 1; index <= 4; index++) {
                String name = "DEMO-" + institute.key().toUpperCase(Locale.ROOT) + "-LAB-" + String.format("%02d", index);
                String naturalKey = institution.getId() + ":" + name;
                save("ROOM", institute.key() + ":" + name, "DEMO_ONLY", null, () -> cache.get(naturalKey),
                        RoomEntity::new, room -> {
                            room.setInstitutionId(institution.getId());
                            room.setName(name);
                            room.setRoomType("lab");
                            room.setCapacity(35);
                            room.setEquipmentTags(List.of("DEMO_SEED", "COMPUTERS", "LAB"));
                        }, rooms, cache, RoomEntity::getId, naturalKey);
            }
        }
    }

    private void seedTimeSlots(Map<String, InstitutionEntity> institutionMap) {
        Map<String, TimeSlotEntity> cache = new HashMap<>();
        for (TimeSlotEntity entity : timeSlots.findAll()) {
            cache.put(slotKey(entity.getInstitutionId(), entity.getDayOfWeek(), entity.getPeriod(), entity.getShift()), entity);
        }
        for (CampusDemoCatalog.InstituteSpec institute : CampusDemoCatalog.institutes()) {
            InstitutionEntity institution = required(institutionMap, institute.key(), "institution");
            for (String shift : List.of("FIRST", "SECOND")) {
                LocalTime shiftStart = shift.equals("FIRST") ? LocalTime.of(8, 0) : LocalTime.of(13, 30);
                for (int day = 1; day <= 5; day++) {
                    for (int period = 1; period <= 5; period++) {
                        int dayOfWeek = day;
                        int periodNumber = period;
                        int minutes = (periodNumber - 1) * 60 + (periodNumber > 3 ? 15 : 0);
                        LocalTime start = shiftStart.plusMinutes(minutes);
                        LocalTime end = start.plusMinutes(50);
                        String naturalKey = slotKey(institution.getId(), dayOfWeek, periodNumber, shift);
                        save("TIME_SLOT", institute.key() + ":" + dayOfWeek + ":" + periodNumber + ":" + shift,
                                "DEMO_ONLY", null, () -> cache.get(naturalKey), TimeSlotEntity::new, entity -> {
                                    entity.setInstitutionId(institution.getId());
                                    entity.setDayOfWeek(dayOfWeek);
                                    entity.setPeriod(periodNumber);
                                    entity.setShift(shift);
                                    entity.setStartsAt(start);
                                    entity.setEndsAt(end);
                                }, timeSlots, cache, TimeSlotEntity::getId, naturalKey);
                    }
                }
            }
        }
    }

    private void seedConstraints(Map<String, InstitutionEntity> institutionMap) {
        Map<String, SchedulingConstraintEntity> cache = new HashMap<>();
        for (SchedulingConstraintEntity entity : constraints.findAll()) {
            cache.put(entity.getInstitutionId() + ":" + entity.getKey(), entity);
        }
        Map<String, Object> defaults = Map.of("gap_weight", 10, "day_spread_weight", 5, "load_balance_weight", 5);
        for (CampusDemoCatalog.InstituteSpec institute : CampusDemoCatalog.institutes()) {
            InstitutionEntity institution = required(institutionMap, institute.key(), "institution");
            for (Map.Entry<String, Object> entry : defaults.entrySet()) {
                String naturalKey = institution.getId() + ":" + entry.getKey();
                save("CONSTRAINT", institute.key() + ":" + entry.getKey(), "DEMO_ONLY", null,
                        () -> cache.get(naturalKey), SchedulingConstraintEntity::new, entity -> {
                            entity.setInstitutionId(institution.getId());
                            entity.setKey(entry.getKey());
                            entity.setKind("soft");
                            entity.setValue(Map.of("value", entry.getValue()));
                        }, constraints, cache, SchedulingConstraintEntity::getId, naturalKey);
            }
        }
    }

    private <T extends BaseEntity> T save(String type, String naturalKey, String verificationStatus,
                                          String sourceUrl, Supplier<T> existing, Supplier<T> factory,
                                          java.util.function.Consumer<T> initialize,
                                          JpaRepository<T, String> repository, Map<String, T> cache,
                                          Function<T, String> cacheKey, String cacheLookup) {
        if (!VERIFICATION.contains(verificationStatus))
            throw new IllegalArgumentException("Invalid campus demo verification status: " + verificationStatus);
        String storedType = type.toLowerCase(Locale.ROOT);
        Optional<CampusDemoSeedRecordEntity> provenance = seedRecords.findByDatasetKeyAndEntityTypeAndNaturalKey(
                CampusDemoCatalog.DATASET, storedType, naturalKey);
        if (provenance.isPresent()) {
            T stored = repository.findById(provenance.get().getEntityId())
                    .orElseThrow(() -> new IllegalStateException("Seed provenance references a missing " + type
                            + " entity for " + naturalKey));
            increment(skipped, type);
            cache.put(cacheLookup, stored);
            return stored;
        }

        T entity = existing.get();
        boolean isNew = entity == null;
        if (isNew) {
            entity = factory.get();
            initialize.accept(entity);
            entity = repository.save(entity);
            increment(created, type);
        } else {
            increment(skipped, type);
        }
        cache.put(cacheKey.apply(entity), entity);
        cache.put(cacheLookup, entity);
        CampusDemoSeedRecordEntity record = new CampusDemoSeedRecordEntity();
        record.setDatasetKey(CampusDemoCatalog.DATASET);
        record.setEntityType(storedType);
        record.setNaturalKey(naturalKey);
        record.setEntityId(entity.getId());
        record.setVerificationStatus(verificationStatus);
        record.setSourceUrl(sourceUrl);
        record.setSchemeYear(type.equals("ACADEMIC_SCHEME") || type.equals("COURSE_OFFERING")
                || type.equals("STUDENT_BATCH") ? SCHEME_YEAR : null);
        record.setCreatedAt(LocalDateTime.now());
        seedRecords.save(record);
        return entity;
    }

    private static String uniqueDemoEmail(String name, Set<String> usedEmails) {
        String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", ".")
                .replaceAll("^\\.|\\.$", "");
        for (int attempt = 0; attempt < 10_000; attempt++) {
            String email = slug + String.format("%04d", ThreadLocalRandom.current().nextInt(10_000))
                    + "@demo.ts-sc.local";
            if (usedEmails.add(email.toLowerCase(Locale.ROOT))) return email;
        }
        throw new IllegalStateException("Could not allocate a unique demo faculty email for " + name);
    }

    private static <T> Map<String, T> index(List<T> values, Function<T, String> key) {
        Map<String, T> map = new HashMap<>();
        values.forEach(value -> map.putIfAbsent(key.apply(value), value));
        return map;
    }

    private static String departmentKey(String departmentId, String name) {
        return departmentId + ":" + name;
    }

    private static String facultyKey(String departmentId, String name) {
        return departmentId + ":" + name;
    }

    private static String courseKey(String departmentId, String code) {
        return departmentId + ":" + code;
    }

    private static String offeringKey(String schemeId, String courseId, Integer semester) {
        return schemeId + ":" + courseId + ":" + semester;
    }

    private static String sectionNaturalKey(String programId, Integer semester, String sectionName) {
        return programId + ":" + semester + ":" + sectionName;
    }

    private static String slotKey(String institutionId, Integer day, Integer period, String shift) {
        return institutionId + ":" + day + ":" + period + ":" + shift;
    }

    private static <T> T required(Map<String, T> values, String key, String type) {
        T value = values.get(key);
        if (value == null) throw new IllegalStateException("Campus demo " + type + " is unavailable: " + key);
        return value;
    }

    private static void increment(Map<String, Integer> counts, String key) {
        counts.merge(key, 1, Integer::sum);
    }
}
