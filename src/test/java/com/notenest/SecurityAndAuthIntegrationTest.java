package com.notenest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notenest.entity.User;
import com.notenest.entity.enums.Role;
import com.notenest.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndAuthIntegrationTest {

    @TestConfiguration
    static class TestAdminControllerConfig {
        @RestController
        static class TestAdminController {
            @GetMapping("/api/admin/ping")
            Map<String, String> ping() {
                return Map.of("status", "ok");
            }
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    /**
     * Fetches the real XSRF-TOKEN cookie from GET /api/auth/csrf, matching
     * the exact flow our HTML/JavaScript frontend performs in the browser.
     */
    private Cookie fetchCsrfCookie() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andReturn();
        Cookie xsrf = res.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        return xsrf;
    }

    @Test
    void csrfEndpointReturnsTokenAndRejectsPostWithoutCsrf() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        assertThat(xsrf.getValue()).isNotBlank();

        // Missing CSRF token MUST be rejected with 403 Forbidden
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "test@college.edu", "password", "Pass1234"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void registerHashesPasswordForcesStudentRoleAndHidesSecrets() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        String payload = json(Map.of(
                "fullName", "Priya Sharma",
                "email", "Priya@College.edu",
                "password", "SecurePass123",
                "department", "Computer Science",
                "semester", 4,
                "role", "ADMIN" // Attempted privilege escalation MUST be ignored
        ));

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("priya@college.edu"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("SecurePass123");

        User saved = userRepository.findByEmailIgnoreCase("priya@college.edu").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("SecurePass123", saved.getPasswordHash())).isTrue();
        assertThat(saved.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void registerRejectsDuplicateEmailAndInvalidInputs() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        String valid = json(Map.of(
                "fullName", "Arjun Nair",
                "email", "arjun@college.edu",
                "password", "StrongPass1",
                "department", "ECE",
                "semester", 3
        ));

        mockMvc.perform(post("/api/auth/register")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isCreated());

        // Duplicate email -> 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists."));

        // Invalid fields -> 400 Bad Request with fieldErrors
        String invalid = json(Map.of(
                "fullName", "A",
                "email", "not-an-email",
                "password", "weak",
                "department", "",
                "semester", 12
        ));

        mockMvc.perform(post("/api/auth/register")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.semester").exists());
    }

    @Test
    void loginMeLogoutAndSessionExpirationWorkSecurely() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        userRepository.save(new User("Kiran", "kiran@college.edu",
                passwordEncoder.encode("MyPass123"), Role.STUDENT, "CS", 5));

        // Wrong password -> 401
        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "kiran@college.edu", "password", "Wrong999"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));

        // Unauthenticated /api/auth/me -> 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // Pre-login session (for fixation rotation check)
        MockHttpSession preLoginSession = new MockHttpSession();
        String oldSessionId = preLoginSession.getId();

        // Successful login
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .session(preLoginSession)
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "kiran@college.edu", "password", "MyPass123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("kiran@college.edu"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        MockHttpSession authSession = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(authSession).isNotNull();
        assertThat(authSession.getId()).isNotEqualTo(oldSessionId); // Session fixation protection!

        // Authenticated /api/auth/me works
        mockMvc.perform(get("/api/auth/me").session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Kiran"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        // Logout invalidates session and expires cookie
        MvcResult logoutResult = mockMvc.perform(post("/api/auth/logout")
                        .session(authSession)
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Signed out successfully."))
                .andReturn();

        Cookie jsessionCookie = logoutResult.getResponse().getCookie("JSESSIONID");
        assertThat(jsessionCookie).isNotNull();
        assertThat(jsessionCookie.getMaxAge()).isZero();
        assertThat(authSession.isInvalid()).isTrue();

        // After expiration/invalidation, /api/auth/me MUST return 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledUserCannotLogin() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        User disabled = new User("Blocked", "blocked@college.edu",
                passwordEncoder.encode("Pass1234"), Role.STUDENT, "IT", 2);
        disabled.setActive(false);
        userRepository.save(disabled);

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "blocked@college.edu", "password", "Pass1234"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Your account has been deactivated. Please contact an administrator."));
    }

    @Test
    void adminApisAreRestrictedToAdminRoleOnly() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        userRepository.save(new User("Student", "student@college.edu",
                passwordEncoder.encode("Pass1234"), Role.STUDENT, "CS", 4));
        userRepository.save(new User("Admin", "admin@notenest.local",
                passwordEncoder.encode("AdminPass1"), Role.ADMIN, "Administration", 8));

        // 1. Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/ping"))
                .andExpect(status().isUnauthorized());

        // 2. Student -> 403 Forbidden
        MvcResult studentLogin = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "student@college.edu", "password", "Pass1234"))))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession studentSession = (MockHttpSession) studentLogin.getRequest().getSession(false);

        mockMvc.perform(get("/api/admin/ping").session(studentSession))
                .andExpect(status().isForbidden());

        // 3. Admin -> 200 OK
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "admin@notenest.local", "password", "AdminPass1"))))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession adminSession = (MockHttpSession) adminLogin.getRequest().getSession(false);

        mockMvc.perform(get("/api/admin/ping").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }
}
