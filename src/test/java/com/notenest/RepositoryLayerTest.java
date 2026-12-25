package com.notenest;

import com.notenest.entity.*;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.NoteType;
import com.notenest.entity.enums.RequestStatus;
import com.notenest.entity.enums.Role;
import com.notenest.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryLayerTest {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private SubjectRepository subjectRepository;
    @Autowired
    private NoteRepository noteRepository;
    @Autowired
    private RatingRepository ratingRepository;
    @Autowired
    private NoteRequestRepository noteRequestRepository;
    @Autowired
    private DownloadRepository downloadRepository;

    private User createStudent(String name, String email) {
        User u = new User(name, email, "$2a$10$dummyhashedpasswordvalue", Role.STUDENT, "Computer Science", 4);
        return userRepository.saveAndFlush(u);
    }

    private Subject createSubject(String name, String code, int semester) {
        Subject s = new Subject(name, code, semester, "Computer Science", "Sample description");
        return subjectRepository.saveAndFlush(s);
    }

    private Note createNote(User uploader, Subject subject, String title, String topic, String hash, String storedName) {
        Note n = new Note();
        n.setTitle(title);
        n.setTopic(topic);
        n.setDescription("Detailed exam notes");
        n.setSemester(subject.getSemester());
        n.setSubject(subject);
        n.setUploader(uploader);
        n.setNoteType(NoteType.PDF);
        n.setOriginalFilename(title + ".pdf");
        n.setStoredFilename(storedName);
        n.setFilePath("notes/" + storedName);
        n.setMimeType("application/pdf");
        n.setFileSize(2048L);
        n.setFileHash(hash);
        n.setStatus(NoteStatus.ACTIVE);
        return noteRepository.saveAndFlush(n);
    }

    @Test
    void duplicateFileHashShouldBeRejected() {
        User student = createStudent("Asha", "asha@college.edu");
        Subject dbms = createSubject("DBMS", "CS301", 4);
        String sameHash = "a".repeat(64);

        createNote(student, dbms, "DBMS Unit 1", "ER Diagrams", sameHash, "file-1.pdf");

        assertThat(noteRepository.existsByFileHash(sameHash)).isTrue();
        assertThatThrownBy(() ->
                createNote(student, dbms, "Renamed Copy", "ER Diagrams", sameHash, "file-2.pdf")
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void searchNotesFiltersBySubjectSemesterTypeAndKeyword() {
        User student = createStudent("Vikram", "vikram@college.edu");
        Subject dbms = createSubject("Database Management Systems", "CS301", 4);
        Subject os = createSubject("Operating Systems", "CS302", 4);

        createNote(student, dbms, "Normalization Notes", "BCNF and 3NF", "b".repeat(64), "n1.pdf");
        createNote(student, os, "CPU Scheduling", "Round Robin", "c".repeat(64), "n2.pdf");

        Page<Note> result = noteRepository.searchNotes(
                NoteStatus.ACTIVE, dbms.getId(), 4, NoteType.PDF, "bcnf", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getTitle()).isEqualTo("Normalization Notes");
    }

    @Test
    void ratingUniquenessAndAverageCalculationWork() {
        User uploader = createStudent("Neha", "neha@college.edu");
        User rater1 = createStudent("Kiran", "kiran@college.edu");
        User rater2 = createStudent("Arjun", "arjun@college.edu");
        Subject dsa = createSubject("Data Structures", "CS201", 3);
        Note note = createNote(uploader, dsa, "Trees & Graphs", "BFS DFS", "d".repeat(64), "dsa.pdf");

        ratingRepository.saveAndFlush(new Rating(note, rater1, 5, "Excellent notes!"));
        ratingRepository.saveAndFlush(new Rating(note, rater2, 3, "Good summary."));

        assertThat(ratingRepository.countByNoteId(note.getId())).isEqualTo(2);
        assertThat(ratingRepository.calculateAverageStarsByNoteId(note.getId())).isEqualTo(4.0);

        // Same user cannot create a second rating row for the same note
        assertThatThrownBy(() ->
                ratingRepository.saveAndFlush(new Rating(note, rater1, 4, "Duplicate row"))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void downloadCheckAndNoteRequestFlowWork() {
        User uploader = createStudent("Divya", "divya@college.edu");
        User downloader = createStudent("Rohan", "rohan@college.edu");
        Subject net = createSubject("Computer Networks", "CS401", 5);
        Note note = createNote(uploader, net, "TCP/IP Notes", "Routing", "e".repeat(64), "net.pdf");

        assertThat(downloadRepository.existsByNoteIdAndUserId(note.getId(), downloader.getId())).isFalse();
        downloadRepository.saveAndFlush(new Download(note, downloader));
        assertThat(downloadRepository.existsByNoteIdAndUserId(note.getId(), downloader.getId())).isTrue();

        NoteRequest request = new NoteRequest();
        request.setRequester(downloader);
        request.setSubject(net);
        request.setTitle("Need Subnetting Cheat Sheet");
        request.setTopic("CIDR Subnetting");
        request.setSemester(5);
        request.setStatus(RequestStatus.OPEN);
        noteRequestRepository.saveAndFlush(request);

        assertThat(noteRequestRepository.filterRequests(RequestStatus.OPEN, net.getId(), 5)).hasSize(1);
    }
}
