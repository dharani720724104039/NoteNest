# NoteNest – Smart Notes Exchange Platform

A full-stack academic notes sharing web application built with **Java 25 LTS, Spring Boot, Spring Security, Spring Data JPA, MySQL 8.0, HTML, CSS, and JavaScript**.

---

## Project Status

- [x] **Phase 1:** Project Architecture, Folder Structure & Database Design
- [x] **Phase 2:** Spring Boot Setup, MySQL Connection, Entities & Repositories
- [x] **Phase 3:** Spring Security, Registration, Login, CSRF & Global Error Handling
- [x] **Phase 4:** Core APIs (Upload + SHA-256 Duplicate Detection, Search, Preview/Download, Ratings, Requests, Admin)
- [x] **Phase 5:** Black & Gold Editorial Responsive Frontend UI
- [ ] **Phase 6:** Final Polish, Packaging, GitHub & Free Deployment Setup

---

## Phase 1 Documentation

Read these beginner-friendly guides in order:
1. [01-ARCHITECTURE.md](docs/01-ARCHITECTURE.md) — How the whole app works, security, duplicate detection, and roadmap.
2. [02-FOLDER-STRUCTURE.md](docs/02-FOLDER-STRUCTURE.md) — Explanation of every folder and file we will build.
3. [03-DATABASE-DESIGN.md](docs/03-DATABASE-DESIGN.md) — Visual ER diagram, all 6 tables, and SQL examples.

Database scripts:
- [database/schema.sql](database/schema.sql) — Creates `notenest_db` and all 6 tables.
- [database/seed.sql](database/seed.sql) — Inserts 12 starter college subjects (semesters 1–8).

---

## Environment Check (Already Detected on This PC)

| Tool | Status |
|---|---|
| Java 25 (Temurin OpenJDK LTS) | Installed |
| MySQL Server 8.0 (`MySQL80`) | Installed & Running |
| Git | Installed |
| Maven | Not in PATH — we will include the Maven Wrapper (`mvnw.cmd`) in Phase 2 |
