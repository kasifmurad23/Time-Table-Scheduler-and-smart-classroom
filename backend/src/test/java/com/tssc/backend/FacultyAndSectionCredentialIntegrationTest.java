package com.tssc.backend;

import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.DepartmentEntity;
import com.tssc.backend.entity.FacultyEntity;
import com.tssc.backend.entity.InstitutionEntity;
import com.tssc.backend.entity.ProgramEntity;
import com.tssc.backend.entity.SectionEntity;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.DepartmentRepository;
import com.tssc.backend.repository.FacultyRepository;
import com.tssc.backend.repository.InstitutionRepository;
import com.tssc.backend.repository.ProgramRepository;
import com.tssc.backend.repository.RefreshTokenRepository;
import com.tssc.backend.repository.SectionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class FacultyAndSectionCredentialIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private AppUserRepository users;
    @Autowired private FacultyRepository faculties;
    @Autowired private DepartmentRepository departments;
    @Autowired private InstitutionRepository institutions;
    @Autowired private ProgramRepository programs;
    @Autowired private SectionRepository sections;
    @Autowired private RefreshTokenRepository refreshTokens;
    @Autowired private PasswordEncoder passwords;
    @MockBean private JavaMailSender mailSender;

    @Test
    void adminCreatesImmediatelyUsableAccountAndCanResetWithoutEmail() throws Exception {
        FacultyEntity faculty = createFaculty();
        String path = "/api/admin/faculty-accounts/" + faculty.getId();
        String initialPassword = "Initial-Strong-93!";

        mvc.perform(post(path).with(user("faculty").roles("FACULTY"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"official_email\":\"" + faculty.getEmail() + "\",\"password\":\"" + initialPassword + "\"}"))
                .andExpect(status().isForbidden());

        MvcResult created = mvc.perform(post(path).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"official_email\":\"" + faculty.getEmail() + "\",\"password\":\"" + initialPassword + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login_email").value(faculty.getEmail()))
                .andExpect(jsonPath("$.password").value(initialPassword))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andReturn();

        assertTrue(created.getResponse().getContentAsString().contains(initialPassword));
        AppUser account = users.findByEmailIgnoreCase(faculty.getEmail()).orElseThrow();
        assertNotEquals(initialPassword, account.getPasswordHash());
        assertTrue(passwords.matches(initialPassword, account.getPasswordHash()));
        assertTrue(account.isEnabled());
        assertFalse(account.isMustChangePassword());
        assertFalse(account.isCredentialDeliveryPending());
        verifyNoInteractions(mailSender);
        mvc.perform(get("/api/admin/faculty-accounts").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.faculty_id == '" + faculty.getId() + "')].status").value(org.hamcrest.Matchers.contains("active")))
                .andExpect(jsonPath("$[?(@.faculty_id == '" + faculty.getId() + "')].login_email").value(org.hamcrest.Matchers.contains(faculty.getEmail())));

        mvc.perform(post(path).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"official_email\":\"" + faculty.getEmail() + "\",\"password\":\"" + initialPassword + "\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/admin/faculty-accounts/" + UUID.randomUUID())
                        .with(user("faculty").roles("FACULTY"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"official_email\":\"" + faculty.getEmail() + "\",\"password\":\"" + initialPassword + "\"}"))
                .andExpect(status().isForbidden());

        String initialLoginToken = login(faculty.getEmail(), initialPassword, false);
        mvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + initialLoginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current_password\":\"Incorrect-Password-9!\","
                                + "\"new_password\":\"New-Strong-Password-93\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect."));
        mvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + initialLoginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current_password\":\"" + initialPassword
                                + "\",\"new_password\":\"New-Strong-Password-93\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.must_change_password").value(false));
        account = users.findById(account.getId()).orElseThrow();
        assertFalse(account.isMustChangePassword());
        assertTrue(passwords.matches("New-Strong-Password-93", account.getPasswordHash()));
        assertFalse(passwords.matches(initialPassword, account.getPasswordHash()));
        assertEquals(1, account.getAuthVersion());
        assertEquals(1, refreshTokens.findByUserIdAndRevokedAtIsNull(account.getId()).size());
        verifyNoInteractions(mailSender);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + faculty.getEmail() + "\",\"password\":\"" + initialPassword + "\"}"))
                .andExpect(status().isUnauthorized());

        String currentToken = login(faculty.getEmail(), "New-Strong-Password-93", false);
        String resetPassword = "Reset-Strong-Password-84!";
        mvc.perform(post(path + "/reset-password").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + resetPassword + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").value(resetPassword));
        assertFalse(passwords.matches("New-Strong-Password-93", users.findById(account.getId()).orElseThrow().getPasswordHash()));
        assertTrue(passwords.matches(resetPassword, users.findById(account.getId()).orElseThrow().getPasswordHash()));
        assertTrue(refreshTokens.findByUserIdAndRevokedAtIsNull(account.getId()).isEmpty());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + currentToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch(path + "/active").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(patch(path + "/active").with(user("faculty").roles("FACULTY"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + faculty.getEmail() + "\",\"password\":\"" + resetPassword + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch(path + "/active").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
        String resetLoginToken = login(faculty.getEmail(), resetPassword, false);
        mvc.perform(patch(path + "/active").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + resetLoginToken))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(mailSender);
    }

    @Test
    void facultyRegistrationRoutesAreUnavailable() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"self@example.test\",\"password\":\"a-password\",\"role\":\"FACULTY\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/faculty-registration").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonFacultyCannotUseFacultySelfServicePasswordChange() throws Exception {
        String email = "admin-password-policy-" + UUID.randomUUID() + "@example.test";
        String currentPassword = "Admin-Current-Password-93!";
        AppUser admin = users.save(new AppUser(email, passwords.encode(currentPassword), "ADMIN"));
        String token = login(email, currentPassword, false);

        mvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current_password\":\"" + currentPassword
                                + "\",\"new_password\":\"New-Admin-Password-94!\"}"))
                .andExpect(status().isForbidden());

        AppUser unchanged = users.findById(admin.getId()).orElseThrow();
        assertTrue(passwords.matches(currentPassword, unchanged.getPasswordHash()));
        assertEquals(0, unchanged.getAuthVersion());
    }

    @Test
    void facultyEmailsAreTrimmedUniqueCaseInsensitivelyButNamesMayRepeat() throws Exception {
        InstitutionEntity institution = new InstitutionEntity();
        institution.setName("Faculty Email Test " + UUID.randomUUID());
        institution.setCreatedAt(java.time.LocalDateTime.now());
        institution = institutions.save(institution);
        DepartmentEntity cse = createDepartment(institution.getId(), "Computer Science Engineering");
        DepartmentEntity it = createDepartment(institution.getId(), "Information Technology");
        String duplicateName = "Rahul Sharma";
        String email = "faculty-email-" + UUID.randomUUID() + "@college.example";

        MvcResult first = createFacultyThroughAdmin(institution.getId(), cse.getId(), duplicateName,
                "  " + email.toUpperCase(java.util.Locale.ROOT) + "  ");
        MvcResult second = createFacultyThroughAdmin(institution.getId(), it.getId(), duplicateName,
                "second-" + email);
        String firstId = com.jayway.jsonpath.JsonPath.read(first.getResponse().getContentAsString(), "$.id");
        String secondId = com.jayway.jsonpath.JsonPath.read(second.getResponse().getContentAsString(), "$.id");
        assertNotEquals(firstId, secondId);
        assertEquals(email, com.jayway.jsonpath.JsonPath.read(first.getResponse().getContentAsString(), "$.email"));

        mvc.perform(post("/api/admin/faculty").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(facultyPayload(institution.getId(), cse.getId(), "Different Name", email)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("already assigned")));

        mvc.perform(put("/api/admin/faculty/" + secondId).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fields\":{\"email\":\"" + email.toUpperCase(java.util.Locale.ROOT) + "\"}}"))
                .andExpect(status().isConflict());
        assertEquals("second-" + email,
                faculties.findById(secondId).orElseThrow().getEmail());
    }

    @Test
    void facultyMasterEmailCannotDuplicateExistingLoginEmail() throws Exception {
        InstitutionEntity institution = new InstitutionEntity();
        institution.setName("User Email Collision Test " + UUID.randomUUID());
        institution.setCreatedAt(java.time.LocalDateTime.now());
        institution = institutions.save(institution);
        String email = "existing-login-" + UUID.randomUUID() + "@college.example";
        users.save(new AppUser(email.toUpperCase(java.util.Locale.ROOT), passwords.encode("unrelated-user-password"), "ADMIN"));

        mvc.perform(post("/api/admin/faculty").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(facultyPayload(institution.getId(), null, "Faculty Email Conflict", " " + email + " ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("login account")));
    }

    @Test
    void facultyAccountCreationWorksWithoutSmtpConfiguration() throws Exception {
        FacultyEntity faculty = createFaculty();
        String password = "No-Smtp-Password-44!";

        mvc.perform(post("/api/admin/faculty-accounts/" + faculty.getId())
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"official_email\":\"" + faculty.getEmail()
                                + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated());

        AppUser created = users.findByEmailIgnoreCase(faculty.getEmail()).orElseThrow();
        assertTrue(created.isEnabled());
        assertTrue(passwords.matches(password, created.getPasswordHash()));
        verifyNoInteractions(mailSender);
    }

    @Test
    void sectionPasskeyIsHashedSharedAndResetInvalidatesPreviousKey() throws Exception {
        SectionEntity section = createSection();
        String adminPath = "/api/admin/sections/access/" + section.getId();
        MvcResult generated = mvc.perform(post(adminPath + "/credentials").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passkey").isNotEmpty())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andReturn();
        String code = com.jayway.jsonpath.JsonPath.read(generated.getResponse().getContentAsString(), "$.section_code");
        String passkey = com.jayway.jsonpath.JsonPath.read(generated.getResponse().getContentAsString(), "$.passkey");
        section = sections.findById(section.getId()).orElseThrow();
        assertEquals(code, section.getCode());
        assertNotEquals(passkey, section.getPasskeyHash());
        assertTrue(passwords.matches(passkey, section.getPasskeyHash()));

        mvc.perform(post("/api/sections/access").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"passkey\":\"" + passkey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.section.id").value(section.getId()));

        MvcResult reset = mvc.perform(post(adminPath + "/reset").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andReturn();
        String newPasskey = com.jayway.jsonpath.JsonPath.read(reset.getResponse().getContentAsString(), "$.passkey");
        assertNotEquals(passkey, newPasskey);
        assertEquals(code, com.jayway.jsonpath.JsonPath.read(reset.getResponse().getContentAsString(), "$.section_code"));
        mvc.perform(post("/api/sections/access").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"passkey\":\"" + passkey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false));
        mvc.perform(post("/api/sections/access").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"passkey\":\"" + newPasskey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mvc.perform(post(adminPath + "/reset").with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mvc.perform(patch(adminPath + "/active").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/sections/access").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"passkey\":\"" + newPasskey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false));
    }

    private FacultyEntity createFaculty() {
        FacultyEntity faculty = new FacultyEntity();
        faculty.setName("Managed Faculty " + UUID.randomUUID());
        faculty.setEmail("managed-" + UUID.randomUUID() + "@college.example");
        faculty.setCreatedAt(java.time.LocalDateTime.now());
        return faculties.save(faculty);
    }

    private DepartmentEntity createDepartment(String institutionId, String name) {
        DepartmentEntity department = new DepartmentEntity();
        department.setInstitutionId(institutionId);
        department.setName(name);
        department.setCreatedAt(java.time.LocalDateTime.now());
        return departments.save(department);
    }

    private MvcResult createFacultyThroughAdmin(String institutionId, String departmentId,
                                                 String name, String email) throws Exception {
        return mvc.perform(post("/api/admin/faculty").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(facultyPayload(institutionId, departmentId, name, email)))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private String facultyPayload(String institutionId, String departmentId, String name, String email) {
        String department = departmentId == null ? "null" : "\"" + departmentId + "\"";
        return "{\"fields\":{\"institution_id\":\"" + institutionId + "\",\"department_id\":" + department
                + ",\"name\":\"" + name + "\",\"email\":\"" + email
                + "\",\"max_weekly_load\":18}}";
    }

    private SectionEntity createSection() {
        InstitutionEntity institution = new InstitutionEntity();
        institution.setName("Credential Test " + UUID.randomUUID());
        institution.setCreatedAt(java.time.LocalDateTime.now());
        institution = institutions.save(institution);
        DepartmentEntity department = new DepartmentEntity();
        department.setInstitutionId(institution.getId());
        department.setName("Computer Science Engineering");
        department.setCreatedAt(java.time.LocalDateTime.now());
        department = departments.save(department);
        ProgramEntity program = new ProgramEntity();
        program.setDepartmentId(department.getId());
        program.setName("Bachelor of Technology");
        program.setCreatedAt(java.time.LocalDateTime.now());
        program = programs.save(program);
        SectionEntity section = new SectionEntity();
        section.setProgramId(program.getId());
        section.setName("A");
        section.setSemester(1);
        section.setStrength(30);
        section.setBatchCount(1);
        section.setCreatedAt(java.time.LocalDateTime.now());
        return sections.save(section);
    }

    private String login(String email, String password, boolean mustChange) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.must_change_password").value(mustChange))
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.access_token");
    }
}
