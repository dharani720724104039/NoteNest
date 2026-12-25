-- ============================================================
-- NoteNest - Starter Sample Subjects (MySQL 8.0+)
-- NOTE: User accounts (Admin & Demo Student) will be created
-- automatically by Spring Boot using real BCrypt password hashes.
-- ============================================================

USE notenest_db;

INSERT INTO subjects (name, code, semester, department, description) VALUES
    ('Engineering Mathematics I',      'MA101', 1, 'Common',           'Calculus, matrices, and differential equations fundamentals.'),
    ('Programming in C',               'CS101', 1, 'Computer Science', 'Problem solving, pointers, arrays, and file handling in C.'),
    ('Digital Logic Design',           'EC102', 2, 'Computer Science', 'Boolean algebra, logic gates, combinational and sequential circuits.'),
    ('Data Structures & Algorithms',   'CS201', 3, 'Computer Science', 'Arrays, linked lists, trees, graphs, sorting, and searching.'),
    ('Object-Oriented Programming',    'CS202', 3, 'Computer Science', 'Java OOP concepts: classes, inheritance, polymorphism, and collections.'),
    ('Database Management Systems',    'CS301', 4, 'Computer Science', 'SQL, ER modeling, normalization, transactions, and indexing.'),
    ('Operating Systems',              'CS302', 4, 'Computer Science', 'Processes, threads, CPU scheduling, memory, and file systems.'),
    ('Computer Networks',              'CS401', 5, 'Computer Science', 'OSI/TCP-IP layers, routing, HTTP, DNS, and socket programming.'),
    ('Software Engineering',           'CS402', 5, 'Computer Science', 'SDLC, agile methods, UML diagrams, testing, and project management.'),
    ('Web Technologies',               'CS501', 6, 'Computer Science', 'HTML, CSS, JavaScript, REST APIs, and modern web architecture.'),
    ('Machine Learning Fundamentals',  'CS601', 7, 'Computer Science', 'Supervised and unsupervised learning, evaluation, and neural nets.'),
    ('Cloud Computing & DevOps',       'CS701', 8, 'Computer Science', 'Containers, CI/CD pipelines, cloud storage, and deployment basics.')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    semester = VALUES(semester),
    department = VALUES(department),
    description = VALUES(description);
