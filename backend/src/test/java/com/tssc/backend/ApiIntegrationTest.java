package com.tssc.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.DepartmentEntity;
import com.tssc.backend.entity.FacultyEntity;
import com.tssc.backend.entity.FacultyQualificationEntity;
import com.tssc.backend.entity.InstitutionEntity;
import com.tssc.backend.entity.ProgramEntity;
import com.tssc.backend.entity.RoomEntity;
import com.tssc.backend.entity.SectionCourseEntity;
import com.tssc.backend.entity.SectionEntity;
import com.tssc.backend.entity.CourseEntity;
import com.tssc.backend.entity.TimeSlotEntity;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.CourseRepository;
import com.tssc.backend.repository.DepartmentRepository;
import com.tssc.backend.repository.FacultyQualificationRepository;
import com.tssc.backend.repository.FacultyRepository;
import com.tssc.backend.repository.InstitutionRepository;
import com.tssc.backend.repository.ProgramRepository;
import com.tssc.backend.repository.RoomRepository;
import com.tssc.backend.repository.SectionCourseRepository;
import com.tssc.backend.repository.SectionRepository;
import com.tssc.backend.repository.TimeSlotRepository;
import com.tssc.backend.repository.TimetableEntryRepository;
import com.tssc.backend.repository.TimetableVersionRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "ADMIN_PROVISION_SECRET=test-only-provision-secret")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private FacultyRepository faculties;

    @Autowired
    private DepartmentRepository departments;

    @Autowired
    private InstitutionRepository institutions;

    @Autowired
    private SectionRepository sections;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private SectionCourseRepository sectionCourses;

    @Autowired
    private ProgramRepository programs;

    @Autowired
    private FacultyQualificationRepository qualifications;

    @Autowired
    private RoomRepository rooms;

    @Autowired
    private TimeSlotRepository timeSlots;

    @Autowired
    private TimetableVersionRepository timetableVersions;

    @Autowired
    private TimetableEntryRepository timetableEntries;

    @Autowired
    private PasswordEncoder passwords;

    @Test
    void adminRoutesRequireAuthenticationAndRole() throws Exception {
        mvc.perform(get("/api/admin/departments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"));
        mvc.perform(get("/api/admin/departments").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("student").roles("STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("forbidden"));
    }

    @Test
    void loginIssuesBcryptBackedUserAndAccessTokenWorksForMe() throws Exception {
        String email = "faculty-" + java.util.UUID.randomUUID() + "@example.test";
        AppUser user = users.save(new AppUser(email, passwords.encode("correct horse battery"), "FACULTY"));
        org.springframework.test.web.servlet.MvcResult login = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("faculty"))
                .andReturn();
        org.junit.jupiter.api.Assertions.assertTrue(passwords.matches("correct horse battery", users.findById(user.getId()).orElseThrow().getPasswordHash()));
        org.junit.jupiter.api.Assertions.assertTrue(login.getResponse().getCookie("refresh_token").isHttpOnly());
        String token = com.jayway.jsonpath.JsonPath.read(login.getResponse().getContentAsString(), "$.access_token");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void loginValidationRejectsMalformedEmail() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }

    @Test
    void initialAdminCanOnlyBeProvisionedWithSecretAndPasswordIsHashed() throws Exception {
        String email = "first-admin-" + java.util.UUID.randomUUID() + "@example.test";
        String password = "unique-test-admin-password";
        mvc.perform(post("/api/auth/provision-admin")
                        .header("X-Provision-Secret", "test-only-provision-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated());

        AppUser provisioned = users.findByEmailIgnoreCase(email).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("ADMIN", provisioned.getRole());
        org.junit.jupiter.api.Assertions.assertNotEquals(password, provisioned.getPasswordHash());
        org.junit.jupiter.api.Assertions.assertTrue(passwords.matches(password, provisioned.getPasswordHash()));

        mvc.perform(post("/api/auth/provision-admin")
                        .header("X-Provision-Secret", "test-only-provision-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"another-" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("admin_already_provisioned"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"public-" + email + "\",\"password\":\"" + password + "\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminEntityUsesInstitutionResponseDtoWithExistingJsonFields() throws Exception {
        mvc.perform(post("/api/admin/institutions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fields\":{\"name\":\"DTO Test Institution\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("DTO Test Institution"))
                .andExpect(jsonPath("$.created_at").isNotEmpty())
                .andExpect(jsonPath("$.passkey_hash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void institutionCanBeCreatedAndDepartmentRequiresItsRealInstitutionId() throws Exception {
        String institutionId = com.jayway.jsonpath.JsonPath.read(
                mvc.perform(post("/api/admin/institutions").contentType(MediaType.APPLICATION_JSON)
                                .content("{\"fields\":{\"name\":\"Setup Institution " + java.util.UUID.randomUUID() + "\"}}"))
                        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/admin/institutions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + institutionId + "')].name").isNotEmpty());

        mvc.perform(post("/api/admin/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fields\":{\"name\":\"Department without institution\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Select an institution for this department."));

        mvc.perform(post("/api/admin/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fields\":{\"name\":\"Department with fake institution\",\"institution_id\":\"" + java.util.UUID.randomUUID() + "\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The selected institution does not exist."));

        mvc.perform(post("/api/admin/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fields\":{\"name\":\"Linked Department\",\"institution_id\":\"" + institutionId + "\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.institution_id").value(institutionId));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void healthAndGenerateRoutesRunInSpringApplication() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        InstitutionEntity institution = new InstitutionEntity();
        institution.setName("Empty generation test institution");
        institution.setCreatedAt(LocalDateTime.now());
        institution = institutions.save(institution);
        long versionsBefore = timetableVersions.count();
        mvc.perform(post("/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"institution_id\":\"" + institution.getId() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("missing_input"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("No student sections")))
                .andExpect(jsonPath("$.entries").isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(versionsBefore, timetableVersions.count());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void malformedGenerationInputGetsClientError() throws Exception {
        mvc.perform(post("/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"institution_id\":\"test\",\"sections\":[{\"id\":\"\",\"strength\":-1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void generationKeepsTheExistingSnakeCaseRequestAndResponseContract() throws Exception {
        GenerationFixture fixture = createGenerationFixture();
        String request = """
                {"institution_id":"%s","sections":[{"id":"%s","strength":20}],
                 "courses":[{"id":"%s","sessions_per_week":1,"lab_required":false,"is_elective":false}],
                 "section_courses":[{"section_id":"%s","course_id":"%s"}],
                 "faculty":[{"id":"%s","max_weekly_load":1}],
                 "rooms":[{"id":"%s","room_type":"classroom","capacity":30}],
                 "time_slots":[{"id":"%s","day_of_week":1,"period":1}],
                 "qualifications":[{"faculty_id":"%s","course_id":"%s"}]}
                """.formatted(fixture.institutionId(), fixture.sectionId(), fixture.courseId(),
                fixture.sectionId(), fixture.courseId(), fixture.facultyId(), fixture.roomId(),
                fixture.timeSlotId(), fixture.facultyId(), fixture.courseId());
        var result = mvc.perform(post("/generate").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.entries[0].section_id").value(fixture.sectionId()))
                .andExpect(jsonPath("$.entries[0].time_slot_id").value(fixture.timeSlotId()))
                .andExpect(jsonPath("$.entries[0].is_elective").value(false))
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.version_id").isNotEmpty())
                .andReturn();
        String versionId = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.version_id");
        org.junit.jupiter.api.Assertions.assertEquals(1, timetableEntries.findByVersionId(versionId).size());
    }

    private GenerationFixture createGenerationFixture() {
        String institutionId = java.util.UUID.randomUUID().toString();
        String departmentId = java.util.UUID.randomUUID().toString();
        String programId = java.util.UUID.randomUUID().toString();
        String sectionId = java.util.UUID.randomUUID().toString();
        String courseId = java.util.UUID.randomUUID().toString();
        String facultyId = java.util.UUID.randomUUID().toString();
        String roomId = java.util.UUID.randomUUID().toString();
        String timeSlotId = java.util.UUID.randomUUID().toString();

        InstitutionEntity institution = new InstitutionEntity();
        institution.setId(institutionId);
        institution.setName("Generation test institution");
        institution.setCreatedAt(LocalDateTime.now());
        institutions.save(institution);

        DepartmentEntity department = new DepartmentEntity();
        department.setId(departmentId);
        department.setInstitutionId(institutionId);
        department.setName("Generation test department");
        department.setCreatedAt(LocalDateTime.now());
        departments.save(department);

        ProgramEntity program = new ProgramEntity();
        program.setId(programId);
        program.setDepartmentId(departmentId);
        program.setName("Generation test program");
        program.setCreatedAt(LocalDateTime.now());
        programs.save(program);

        SectionEntity section = new SectionEntity();
        section.setId(sectionId);
        section.setProgramId(programId);
        section.setName("Generation test section");
        section.setCode("GT-" + sectionId.substring(0, 8));
        section.setPasskeyHash("test-hash");
        section.setSemester(1);
        section.setStrength(20);
        section.setBatchCount(1);
        section.setCreatedAt(LocalDateTime.now());
        sections.save(section);

        CourseEntity course = new CourseEntity();
        course.setId(courseId);
        course.setDepartmentId(departmentId);
        course.setCode("GT-" + courseId.substring(0, 8));
        course.setName("Generation test course");
        course.setCredits(3);
        course.setSessionsPerWeek(1);
        course.setLabRequired(false);
        course.setIsElective(false);
        course.setCreatedAt(LocalDateTime.now());
        courses.save(course);

        SectionCourseEntity assignment = new SectionCourseEntity();
        assignment.setSectionId(sectionId);
        assignment.setCourseId(courseId);
        assignment.setCreatedAt(LocalDateTime.now());
        sectionCourses.save(assignment);

        FacultyEntity faculty = new FacultyEntity();
        faculty.setId(facultyId);
        faculty.setInstitutionId(institutionId);
        faculty.setName("Generation test faculty");
        faculty.setEmail("generation-" + facultyId + "@example.test");
        faculty.setMaxWeeklyLoad(1);
        faculty.setCreatedAt(LocalDateTime.now());
        faculties.save(faculty);

        FacultyQualificationEntity qualification = new FacultyQualificationEntity();
        qualification.setFacultyId(facultyId);
        qualification.setCourseId(courseId);
        qualifications.save(qualification);

        RoomEntity room = new RoomEntity();
        room.setId(roomId);
        room.setInstitutionId(institutionId);
        room.setName("Generation test room");
        room.setRoomType("classroom");
        room.setCapacity(30);
        room.setEquipmentTags(List.of());
        rooms.save(room);

        TimeSlotEntity slot = new TimeSlotEntity();
        slot.setId(timeSlotId);
        slot.setInstitutionId(institutionId);
        slot.setDayOfWeek(1);
        slot.setPeriod(1);
        slot.setStartsAt(LocalTime.of(9, 0));
        slot.setEndsAt(LocalTime.of(10, 0));
        timeSlots.save(slot);

        return new GenerationFixture(institutionId, sectionId, courseId, facultyId, roomId, timeSlotId);
    }

    private record GenerationFixture(String institutionId, String sectionId, String courseId,
                                     String facultyId, String roomId, String timeSlotId) {
    }
}
