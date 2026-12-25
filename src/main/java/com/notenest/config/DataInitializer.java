package com.notenest.config;

import com.notenest.entity.Subject;
import com.notenest.entity.User;
import com.notenest.entity.enums.Role;
import com.notenest.repository.SubjectRepository;
import com.notenest.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds starter college subjects on application startup (only if missing).
 * Optionally seeds an initial ADMIN account using environment variables
 * APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD (never hardcoded!).
 */
@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(SubjectRepository subjectRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.email:${APP_ADMIN_EMAIL:}}") String adminEmail,
                           @Value("${app.admin.password:${APP_ADMIN_PASSWORD:}}") String adminPassword) {
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        List<Subject> defaultSubjects = List.of(
                new Subject("Engineering Mathematics I", "MA101", 1, "Common",
                        "Calculus, matrices, and differential equations fundamentals."),
                new Subject("Programming in C", "CS101", 1, "Computer Science",
                        "Problem solving, pointers, arrays, and file handling in C."),
                new Subject("Digital Logic Design", "EC102", 2, "Computer Science",
                        "Boolean algebra, logic gates, combinational and sequential circuits."),
                new Subject("Data Structures & Algorithms", "CS201", 3, "Computer Science",
                        "Arrays, linked lists, trees, graphs, sorting, and searching."),
                new Subject("Object-Oriented Programming", "CS202", 3, "Computer Science",
                        "Java OOP concepts: classes, inheritance, polymorphism, and collections."),
                new Subject("Database Management Systems", "CS301", 4, "Computer Science",
                        "SQL, ER modeling, normalization, transactions, and indexing."),
                new Subject("Operating Systems", "CS302", 4, "Computer Science",
                        "Processes, threads, CPU scheduling, memory, and file systems."),
                new Subject("Computer Networks", "CS401", 5, "Computer Science",
                        "OSI/TCP-IP layers, routing, HTTP, DNS, and socket programming."),
                new Subject("Software Engineering", "CS402", 5, "Computer Science",
                        "SDLC, agile methods, UML diagrams, testing, and project management."),
                new Subject("Web Technologies", "CS501", 6, "Computer Science",
                        "HTML, CSS, JavaScript, REST APIs, and modern web architecture."),
                new Subject("Machine Learning Fundamentals", "CS601", 7, "Computer Science",
                        "Supervised and unsupervised learning, evaluation, and neural nets."),
                new Subject("Cloud Computing & DevOps", "CS701", 8, "Computer Science",
                        "Containers, CI/CD pipelines, cloud storage, and deployment basics.")
        );

        int inserted = 0;
        for (Subject subject : defaultSubjects) {
            if (!subjectRepository.existsByCodeIgnoreCase(subject.getCode())) {
                subjectRepository.save(subject);
                inserted++;
            }
        }

        if (inserted > 0) {
            log.info("NoteNest seeded {} starter subjects into the database.", inserted);
        }

        seedAdminFromEnv();
    }

    private void seedAdminFromEnv() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            if (userRepository.countByRole(Role.ADMIN) == 0) {
                log.info("No ADMIN account exists yet. Set APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD environment variables to create one on startup.");
            }
            return;
        }

        String normalized = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            return;
        }

        if (adminPassword.length() < 8) {
            log.warn("APP_ADMIN_PASSWORD is shorter than 8 characters; skipping admin seed for security.");
            return;
        }

        User admin = new User(
                "NoteNest Admin",
                normalized,
                passwordEncoder.encode(adminPassword),
                Role.ADMIN,
                "Administration",
                8
        );
        userRepository.save(admin);
        log.info("NoteNest created initial ADMIN account for {}.", normalized);
    }
}
