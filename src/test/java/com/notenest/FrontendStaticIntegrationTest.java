package com.notenest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FrontendStaticIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allHtmlPagesLoadCleanly() throws Exception {
        // Root "/" forwards to static/index.html via Spring Boot WelcomePageHandlerMapping
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        List<String> pages = List.of(
                "/index.html",
                "/login.html",
                "/register.html",
                "/dashboard.html",
                "/upload.html",
                "/note-detail.html",
                "/requests.html",
                "/profile.html",
                "/admin.html"
        );
        for (String page : pages) {
            MvcResult res = mockMvc.perform(get(page))
                    .andExpect(status().isOk())
                    .andReturn();
            String html = res.getResponse().getContentAsString();
            assertThat(html).contains("NoteNest");
            assertThat(html).doesNotContain("passwordHash");
            assertThat(html).doesNotContain("APP_ADMIN_PASSWORD");
        }
    }

    @Test
    void allStylesheetsAndScriptsLoadWithBlackGoldThemeAndSecurityHelpers() throws Exception {
        List<String> cssFiles = List.of(
                "/css/variables.css",
                "/css/style.css",
                "/css/responsive.css"
        );
        for (String css : cssFiles) {
            mockMvc.perform(get(css)).andExpect(status().isOk());
        }

        String vars = mockMvc.perform(get("/css/variables.css"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(vars).contains("#0B0B0D").contains("#D4AF37").contains("#F5F3EE");

        List<String> jsFiles = List.of(
                "/js/api.js",
                "/js/ui.js",
                "/js/landing.js",
                "/js/auth.js",
                "/js/dashboard.js",
                "/js/upload.js",
                "/js/note-detail.js",
                "/js/requests.js",
                "/js/profile.js",
                "/js/admin.js"
        );
        for (String js : jsFiles) {
            MvcResult res = mockMvc.perform(get(js)).andExpect(status().isOk()).andReturn();
            assertThat(res.getResponse().getContentAsString()).doesNotContain("passwordHash");
        }

        String apiJs = mockMvc.perform(get("/js/api.js"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(apiJs).contains("X-XSRF-TOKEN").contains("XSRF-TOKEN");

        String uiJs = mockMvc.perform(get("/js/ui.js"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(uiJs)
                .contains("function escapeHtml")
                .contains("bindPasswordToggles")
                .contains("eyeOff")
                .contains("Hide password")
                .contains("__OTHER__");

        String loginHtml = mockMvc.perform(get("/login.html"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(loginHtml)
                .contains("class=\"password-toggle\"")
                .contains("type=\"button\"")
                .contains("aria-label=\"Show password\"");

        String registerHtml = mockMvc.perform(get("/register.html"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(registerHtml)
                .contains("class=\"password-toggle\"")
                .contains("type=\"button\"")
                .contains("aria-label=\"Show password\"");

        String uploadHtml = mockMvc.perform(get("/upload.html"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(uploadHtml)
                .contains("Enter Subject Name")
                .contains("e.g. Java, Python, Data Structures");

        String requestsHtml = mockMvc.perform(get("/requests.html"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(requestsHtml)
                .contains("Enter Subject Name")
                .contains("e.g. Java, Python, Data Structures");

        String styleCss = mockMvc.perform(get("/css/style.css"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(styleCss)
                .contains(".password-toggle")
                .contains(".custom-subject-field");
    }

    @Test
    void publicSubjectsEndpointWorksForLandingPageDropdowns() throws Exception {
        mockMvc.perform(get("/api/subjects"))
                .andExpect(status().isOk());
    }
}
