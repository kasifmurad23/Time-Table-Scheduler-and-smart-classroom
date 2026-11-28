package com.tssc.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository users;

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
    @WithMockUser(roles = "ADMIN")
    void healthAndGenerateRoutesRunInSpringApplication() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        mvc.perform(post("/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"institution_id\":\"test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.entries").isArray())
                .andExpect(jsonPath("$.entries.length()").value(0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void malformedGenerationInputGetsClientError() throws Exception {
        mvc.perform(post("/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sections\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void generationKeepsTheExistingSnakeCaseRequestAndResponseContract() throws Exception {
        String request = """
                {"institution_id":"i","sections":[{"id":"s","strength":20}],
                 "courses":[{"id":"c","sessions_per_week":1,"lab_required":false,"is_elective":false}],
                 "section_courses":[{"section_id":"s","course_id":"c"}],
                 "faculty":[{"id":"f","max_weekly_load":1}],
                 "rooms":[{"id":"r","room_type":"classroom","capacity":30}],
                 "time_slots":[{"id":"d1p1","day_of_week":1,"period":1}],
                 "qualifications":[{"faculty_id":"f","course_id":"c"}]}
                """;
        mvc.perform(post("/generate").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.entries[0].section_id").value("s"))
                .andExpect(jsonPath("$.entries[0].time_slot_id").value("d1p1"))
                .andExpect(jsonPath("$.entries[0].is_elective").value(false));
    }
}
