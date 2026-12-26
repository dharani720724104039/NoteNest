package com.notenest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notenest.entity.Subject;
import com.notenest.entity.User;
import com.notenest.entity.enums.RequestStatus;
import com.notenest.entity.enums.Role;
import com.notenest.repository.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CoreApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private NoteRepository noteRepository;
    @Autowired private RatingRepository ratingRepository;
    @Autowired private NoteRequestRepository noteRequestRepository;
    @Autowired private DownloadRepository downloadRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User alice;
    private User bob;
    private User admin;
    private Subject dbms;
    private Subject os;

    @BeforeEach
    void setUp() {
        downloadRepository.deleteAll();
        noteRequestRepository.deleteAll();
        ratingRepository.deleteAll();
        noteRepository.deleteAll();
        subjectRepository.deleteAll();
        userRepository.deleteAll();

        alice = userRepository.save(new User("Alice Kumar", "alice@college.edu",
                passwordEncoder.encode("AlicePass1"), Role.STUDENT, "Computer Science", 4));
        bob = userRepository.save(new User("Bob Verma", "bob@college.edu",
                passwordEncoder.encode("BobPass123"), Role.STUDENT, "Computer Science", 4));
        admin = userRepository.save(new User("Admin User", "admin@notenest.local",
                passwordEncoder.encode("AdminPass1"), Role.ADMIN, "Administration", 8));

        dbms = subjectRepository.save(new Subject("Database Management Systems", "CS301", 4,
                "Computer Science", "SQL & Normalization"));
        os = subjectRepository.save(new Subject("Operating Systems", "CS302", 4,
                "Computer Science", "Processes & Scheduling"));
    }

    private Cookie fetchCsrfCookie() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        return res.getResponse().getCookie("XSRF-TOKEN");
    }

    private MockHttpSession loginAs(String email, String password, Cookie xsrf) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    private byte[] pdfBytes(String uniqueContent) {
        return ("%PDF-1.4\n%NoteNest content: " + uniqueContent + "\n%%EOF")
                .getBytes(StandardCharsets.ISO_8859_1);
    }

    private JsonNode uploadPdf(MockHttpSession session, Cookie xsrf, String filename,
                               String content, String title, String topic, Long subjectId) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, "application/pdf", pdfBytes(content));
        MvcResult res = mockMvc.perform(multipart("/api/notes")
                        .file(file)
                        .param("title", title)
                        .param("topic", topic)
                        .param("description", "Exam ready summary")
                        .param("semester", "4")
                        .param("subjectId", String.valueOf(subjectId))
                        .param("noteType", "PDF")
                        .session(session)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.filePath").doesNotExist())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void uploadDuplicateDetectionSearchPreviewAndUniqueDownloadPointsWork() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        MockHttpSession aliceSession = loginAs("alice@college.edu", "AlicePass1", xsrf);
        MockHttpSession bobSession = loginAs("bob@college.edu", "BobPass123", xsrf);

        // Unauthenticated users cannot browse or download notes
        mockMvc.perform(get("/api/notes")).andExpect(status().isUnauthorized());

        // Alice uploads a valid PDF (+10 points)
        JsonNode created = uploadPdf(aliceSession, xsrf, "dbms_unit1.pdf", "UNIQUE_DOC_1",
                "DBMS Normalization Notes", "BCNF and 3NF", dbms.getId());
        long noteId = created.get("id").asLong();
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(10);

        // Bob tries uploading the EXACT same file under a different name -> 409 Duplicate File
        MockMultipartFile dupFile = new MockMultipartFile("file", "totally_renamed.pdf", "application/pdf",
                pdfBytes("UNIQUE_DOC_1"));
        mockMvc.perform(multipart("/api/notes")
                        .file(dupFile)
                        .param("title", "Renamed Copy")
                        .param("topic", "BCNF")
                        .param("semester", "4")
                        .param("subjectId", String.valueOf(dbms.getId()))
                        .session(bobSession)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Duplicate File"))
                .andExpect(jsonPath("$.details.existingNoteId").value(noteId))
                .andExpect(jsonPath("$.details.uploaderName").value("Alice Kumar"));

        // Spoofed PDF bytes rejected with 400
        MockMultipartFile spoofed = new MockMultipartFile("file", "evil.pdf", "application/pdf",
                "NOT_A_PDF_SCRIPT".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/notes")
                        .file(spoofed)
                        .param("title", "Spoofed")
                        .param("topic", "Bad")
                        .param("semester", "4")
                        .param("subjectId", String.valueOf(dbms.getId()))
                        .session(bobSession)
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid File"));

        // Search works by subject + keyword
        mockMvc.perform(get("/api/notes")
                        .param("subjectId", String.valueOf(dbms.getId()))
                        .param("semester", "4")
                        .param("keyword", "bcnf")
                        .session(bobSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("DBMS Normalization Notes"));

        // Preview streams inline with nosniff header (and unauthenticated gets 401)
        mockMvc.perform(get("/api/notes/" + noteId + "/preview"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notes/" + noteId + "/preview").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("inline")));

        // First download by Bob awards +2 points to Alice (10 -> 12)
        mockMvc.perform(get("/api/notes/" + noteId + "/download").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(12);

        // Second download by Bob awards ZERO extra points (still 12!)
        mockMvc.perform(get("/api/notes/" + noteId + "/download").session(bobSession))
                .andExpect(status().isOk());
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(12);

        // Self-download by Alice awards ZERO extra points (still 12!)
        mockMvc.perform(get("/api/notes/" + noteId + "/download").session(aliceSession))
                .andExpect(status().isOk());
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(12);

        // Bob cannot delete Alice's note -> 403 Forbidden
        mockMvc.perform(delete("/api/notes/" + noteId)
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isForbidden());

        // Download history appears on Bob's own profile
        mockMvc.perform(get("/api/users/me/downloads").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].noteId").value(noteId));
    }

    @Test
    void ratingsBlockSelfRatingAwardPointsOnceAndHideEmails() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        MockHttpSession aliceSession = loginAs("alice@college.edu", "AlicePass1", xsrf);
        MockHttpSession bobSession = loginAs("bob@college.edu", "BobPass123", xsrf);

        JsonNode created = uploadPdf(aliceSession, xsrf, "os.pdf", "UNIQUE_OS_DOC",
                "OS Deadlocks", "Banker Algorithm", os.getId());
        long noteId = created.get("id").asLong(); // Alice: +10

        // Alice tries to rate her own note -> 400 Bad Request
        mockMvc.perform(post("/api/notes/" + noteId + "/ratings")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("stars", 5, "reviewText", "Best!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You cannot rate your own note."));

        // Bob rates Alice's note 4 stars -> Alice gets +3 (10 -> 13)
        mockMvc.perform(post("/api/notes/" + noteId + "/ratings")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("stars", 4, "reviewText", "Very clear!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stars").value(4))
                .andExpect(jsonPath("$.userName").value("Bob Verma"))
                .andExpect(jsonPath("$.email").doesNotExist());
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(13);

        // Bob updates rating to 5 stars -> average updates, NO extra points! (still 13)
        mockMvc.perform(post("/api/notes/" + noteId + "/ratings")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("stars", 5, "reviewText", "Updated: amazing!"))))
                .andExpect(status().isOk());
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(13);

        mockMvc.perform(get("/api/notes/" + noteId).session(bobSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1));

        // Leaderboard exposes NO emails or password hashes
        MvcResult lb = mockMvc.perform(get("/api/users/leaderboard").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Alice Kumar"))
                .andExpect(jsonPath("$[0].contributionScore").value(13))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andReturn();
        assertThat(lb.getResponse().getContentAsString()).doesNotContain("alice@college.edu");
    }

    @Test
    void noteRequestsFulfillmentAndAdminModerationWorkWithPermissions() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        MockHttpSession aliceSession = loginAs("alice@college.edu", "AlicePass1", xsrf);
        MockHttpSession bobSession = loginAs("bob@college.edu", "BobPass123", xsrf);
        MockHttpSession adminSession = loginAs("admin@notenest.local", "AdminPass1", xsrf);

        // Bob creates a note request
        MvcResult reqRes = mockMvc.perform(post("/api/requests")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subjectId", dbms.getId(),
                                "title", "Need Indexing Cheat Sheet",
                                "topic", "B+ Trees",
                                "semester", 4,
                                "description", "Short summary for quiz"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andReturn();
        long requestId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asLong();

        // Alice uploads the requested note (+10)
        JsonNode note = uploadPdf(aliceSession, xsrf, "btree.pdf", "UNIQUE_BTREE",
                "B+ Tree Indexing", "B+ Trees", dbms.getId());
        long noteId = note.get("id").asLong();

        // Bob cannot steal credit by fulfilling using Alice's note -> 403 Forbidden
        mockMvc.perform(post("/api/requests/" + requestId + "/fulfill")
                        .param("noteId", String.valueOf(noteId))
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isForbidden());

        // Alice fulfills Bob's request using her own note (+5 bonus -> total 15)
        mockMvc.perform(post("/api/requests/" + requestId + "/fulfill")
                        .param("noteId", String.valueOf(noteId))
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULFILLED"))
                .andExpect(jsonPath("$.fulfilledNoteId").value(noteId));
        assertThat(userRepository.findById(alice.getId()).orElseThrow().getContributionScore()).isEqualTo(15);

        // Student cannot create subjects or hit admin APIs
        mockMvc.perform(post("/api/subjects")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Fake Subject", "code", "XX999", "semester", 1, "department", "CS"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats").session(bobSession))
                .andExpect(status().isForbidden());

        // Admin views stats, hides note, and Bob gets 404 on hidden note
        mockMvc.perform(get("/api/admin/stats").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalNotes").value(1))
                .andExpect(jsonPath("$.activeNotes").value(1));

        mockMvc.perform(patch("/api/admin/notes/" + noteId + "/status")
                        .param("status", "HIDDEN")
                        .session(adminSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        mockMvc.perform(get("/api/notes/" + noteId).session(bobSession))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/notes/" + noteId).session(adminSession))
                .andExpect(status().isOk());

        // Admin cannot deactivate their own account -> 400
        mockMvc.perform(patch("/api/admin/users/" + admin.getId() + "/status")
                        .param("active", "false")
                        .session(adminSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isBadRequest());

        // Alice updates her own profile safely without altering score or role
        mockMvc.perform(put("/api/users/me")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Alice K.",
                                "department", "Computer Science",
                                "semester", 5,
                                "bio", "Love sharing neat DBMS notes!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alice K."))
                .andExpect(jsonPath("$.contributionScore").value(15))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void customSubjectUploadDeduplicationSearchAndValidationWork() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        MockHttpSession aliceSession = loginAs("alice@college.edu", "AlicePass1", xsrf);
        MockHttpSession adminSession = loginAs("admin@notenest.local", "AdminPass1", xsrf);

        // 1. Missing both subjectId and customSubjectName -> 400
        MockMultipartFile f0 = new MockMultipartFile("file", "none.pdf", "application/pdf", pdfBytes("NO_SUBJ"));
        mockMvc.perform(multipart("/api/notes")
                        .file(f0)
                        .param("title", "Missing Subject")
                        .param("topic", "OOP")
                        .param("semester", "3")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isBadRequest());

        // 2. Invalid/unsafe custom subject name -> 400 (and not inserted)
        MockMultipartFile fBad = new MockMultipartFile("file", "bad.pdf", "application/pdf", pdfBytes("BAD_SUBJ"));
        mockMvc.perform(multipart("/api/notes")
                        .file(fBad)
                        .param("title", "Unsafe Subject")
                        .param("topic", "Test")
                        .param("semester", "3")
                        .param("customSubjectName", "<script>alert(1)</script>")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isBadRequest());
        assertThat(subjectRepository.count()).isEqualTo(2);

        // 3. Upload note with custom subject "Java"
        MockMultipartFile javaFile1 = new MockMultipartFile("file", "java_oop.pdf", "application/pdf", pdfBytes("JAVA_1"));
        MvcResult res1 = mockMvc.perform(multipart("/api/notes")
                        .file(javaFile1)
                        .param("title", "Java OOP Fundamentals")
                        .param("topic", "Classes & Inheritance")
                        .param("semester", "3")
                        .param("customSubjectName", "Java")
                        .param("noteType", "PDF")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("Java"))
                .andReturn();
        long javaSubjectId = objectMapper.readTree(res1.getResponse().getContentAsString()).get("subjectId").asLong();

        // 4. Upload second note with "  java  " (different casing/spacing) -> REUSES same Subject row!
        MockMultipartFile javaFile2 = new MockMultipartFile("file", "java_streams.pdf", "application/pdf", pdfBytes("JAVA_2"));
        mockMvc.perform(multipart("/api/notes")
                        .file(javaFile2)
                        .param("title", "Java Streams Guide")
                        .param("topic", "Lambdas & Collectors")
                        .param("semester", "3")
                        .param("customSubjectName", "  java  ")
                        .param("noteType", "PDF")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectId").value(javaSubjectId))
                .andExpect(jsonPath("$.subjectName").value("Java"));
        assertThat(subjectRepository.count()).isEqualTo(3);

        // 5. Search & filter by custom subjectId and keyword both find the 2 Java notes
        mockMvc.perform(get("/api/notes").param("subjectId", String.valueOf(javaSubjectId)).session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/notes").param("keyword", "java").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // 6. Duplicate file upload with a brand-new custom subject must NOT leave an orphan subject
        MockMultipartFile dupJava = new MockMultipartFile("file", "dup.pdf", "application/pdf", pdfBytes("JAVA_1"));
        mockMvc.perform(multipart("/api/notes")
                        .file(dupJava)
                        .param("title", "Dup File")
                        .param("topic", "Test")
                        .param("semester", "3")
                        .param("customSubjectName", "Kotlin")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isConflict());
        assertThat(subjectRepository.existsByNameIgnoreCase("Kotlin")).isFalse();

        // 7. Admin cannot create a duplicate subject name with a different code -> 409 Conflict
        mockMvc.perform(post("/api/subjects")
                        .session(adminSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "java", "code", "JV999", "semester", 3, "department", "CS"))))
                .andExpect(status().isConflict());

        // 8. Note request with custom subject "Python" creates subject & appears in /api/subjects
        mockMvc.perform(post("/api/requests")
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customSubjectName", "Python",
                                "title", "Need Python Decorators Notes",
                                "topic", "Decorators & Generators",
                                "semester", 3
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("Python"));
        assertThat(subjectRepository.existsByNameIgnoreCase("Python")).isTrue();
    }

    @Test
    void adminAndOwnerNoteDeletionCleanUpDownloadsRatingsAndFulfilledRequestsSafely() throws Exception {
        Cookie xsrf = fetchCsrfCookie();
        MockHttpSession aliceSession = loginAs("alice@college.edu", "AlicePass1", xsrf);
        MockHttpSession bobSession = loginAs("bob@college.edu", "BobPass123", xsrf);
        MockHttpSession adminSession = loginAs("admin@notenest.local", "AdminPass1", xsrf);

        // Upload two notes by Alice (note1 will be deleted by Admin, note2 must remain untouched!)
        JsonNode note1 = uploadPdf(aliceSession, xsrf, "delete_me.pdf", "DELETE_TARGET_1",
                "DBMS Transactions", "ACID Properties", dbms.getId());
        long note1Id = note1.get("id").asLong();

        JsonNode note2 = uploadPdf(aliceSession, xsrf, "keep_me.pdf", "KEEP_TARGET_2",
                "OS Memory", "Paging", os.getId());
        long note2Id = note2.get("id").asLong();

        // Bob downloads and rates BOTH notes
        mockMvc.perform(get("/api/notes/" + note1Id + "/download").session(bobSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/notes/" + note2Id + "/download").session(bobSession)).andExpect(status().isOk());

        mockMvc.perform(post("/api/notes/" + note1Id + "/ratings")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("stars", 5, "reviewText", "Great!"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/notes/" + note2Id + "/ratings")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("stars", 4, "reviewText", "Helpful"))))
                .andExpect(status().isOk());

        // Bob creates a note request and Alice fulfills it with note1 (creates fk_requests_fulfilled_note!)
        MvcResult reqRes = mockMvc.perform(post("/api/requests")
                        .session(bobSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subjectId", dbms.getId(),
                                "title", "Need ACID Notes",
                                "topic", "ACID",
                                "semester", 4
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long requestId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/requests/" + requestId + "/fulfill")
                        .param("noteId", String.valueOf(note1Id))
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULFILLED"));

        // Admin deletes note1 via /api/admin/notes/{id} -> MUST succeed despite downloads, ratings & fulfilled request!
        mockMvc.perform(delete("/api/admin/notes/" + note1Id)
                        .session(adminSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Note deleted by administrator."));

        assertThat(noteRepository.existsById(note1Id)).isFalse();
        assertThat(downloadRepository.countByNoteId(note1Id)).isZero();
        assertThat(ratingRepository.countByNoteId(note1Id)).isZero();

        // Fulfilled request is preserved, unlinked, and reopened to OPEN
        var updatedReq = noteRequestRepository.findById(requestId).orElseThrow();
        assertThat(updatedReq.getFulfilledNote()).isNull();
        assertThat(updatedReq.getStatus()).isEqualTo(RequestStatus.OPEN);

        // Unrelated note2 and its downloads/ratings remain completely intact
        assertThat(noteRepository.existsById(note2Id)).isTrue();
        assertThat(downloadRepository.countByNoteId(note2Id)).isEqualTo(1);
        assertThat(ratingRepository.countByNoteId(note2Id)).isEqualTo(1);

        // Owner deletes note2 via /api/notes/{id}
        mockMvc.perform(delete("/api/notes/" + note2Id)
                        .session(aliceSession).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk());
        assertThat(noteRepository.existsById(note2Id)).isFalse();
        assertThat(downloadRepository.countByNoteId(note2Id)).isZero();
        assertThat(ratingRepository.countByNoteId(note2Id)).isZero();
    }
}
