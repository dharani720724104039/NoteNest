# NoteNest — System Architecture & Technical Design

Welcome to **NoteNest – Smart Notes Exchange Platform**!  
This document explains how the entire application works in **simple, beginner-friendly language**.

---

## 1. What Is NoteNest?

NoteNest is a full-stack web application where college students can:
- Create an account and log in securely.
- Upload **PDF** notes and **handwritten note images** (JPG, PNG, WEBP).
- Search and filter notes by **subject, semester, and topic**.
- **Preview** notes right inside the browser and **download** them.
- **Rate (1–5 stars) and review** notes uploaded by classmates.
- **Request missing study materials** when a note isn't available yet.
- Track their **profile and contribution score**.
- Automatically prevent **duplicate uploads** using file hashing (SHA-256).
- Let **Admins** manage users, notes, subjects, and requests from an Admin Dashboard.

---

## 2. How the System Works (Big Picture)

Think of NoteNest like a college library:
- **Frontend (HTML, CSS, JavaScript)** = The **reception desk & reading room** the student sees in the browser.
- **Backend (Java Spring Boot)** = The **librarian** who checks rules, verifies login, checks for duplicate files, and fetches the right data.
- **Database (MySQL)** = The **library catalog** storing users, subjects, note info, ratings, requests, and download logs.
- **File Storage (`uploads/` folder)** = The **bookshelf** where the actual PDF and image files are saved safely on disk.

```mermaid
flowchart LR
    Browser["Student / Admin Browser\n(HTML, CSS, JavaScript)"]
    Security["Spring Security\n(Login, Sessions, Roles)"]
    Controllers["REST Controllers\n(/api/auth, /api/notes, ...)"]
    Services["Service Layer\n(Business Rules & SHA-256)"]
    Repos["Repositories\n(Spring Data JPA / Hibernate)"]
    MySQL[("MySQL 8.0 Database\n(notenest_db)")]
    Disk["File Storage\n(./uploads/notes/)"]

    Browser -->|"HTTP Requests (JSON / Multipart)"| Security
    Security --> Controllers
    Controllers --> Services
    Services --> Repos
    Repos --> MySQL
    Services -->|"Save / Read / Stream Files"| Disk
    Browser -.->|"Static UI Pages"| Controllers
```

### Why put HTML/CSS/JS inside Spring Boot?
We place the frontend files inside `src/main/resources/static/`.
- **Beginner-friendly**: You only start **one server** (`localhost:8080`) instead of two.
- **No CORS errors**: The browser talks to the exact same website address (`http://localhost:8080`).
- **Simple deployment**: One project builds into a single runnable `.jar` file.

---

## 3. Technology Stack (Simple Explanation)

| Layer | Technology | Why We Use It |
|---|---|---|
| Frontend | HTML5, CSS3, Vanilla JS | Fast, no complex build tools, easy to learn and customize. Purple & white modern theme. |
| Backend | Java 21 + Spring Boot 3.3+ | Industry-standard Java framework that handles web APIs cleanly. |
| Security | Spring Security 6 + BCrypt | Protects passwords (one-way hashing) and restricts pages by role (`STUDENT`, `ADMIN`). |
| Database Access | Spring Data JPA + Hibernate | Lets Java talk to MySQL using Java objects instead of writing repetitive SQL everywhere. |
| Database | MySQL 8.0 | Reliable, structured relational database (already installed & running on your PC!). |
| Build Tool | Maven (with Maven Wrapper `mvnw`) | Downloads libraries and builds the app automatically—no manual Maven install needed! |
| File Hashing | Java `MessageDigest` (SHA-256) | Creates a unique digital fingerprint for every uploaded file to catch duplicates. |

---

## 4. Security Architecture

1. **Password Hashing (BCrypt)**
   - We **never** store real passwords in MySQL.
   - When a user registers with `mypassword123`, BCrypt turns it into a random-looking scrambled string like `$2a$10$N9qo8uLOickgx2ZMRZoMye...`.
   - Even if someone opens the database, they cannot read the password.

2. **Authentication & Sessions**
   - Login uses **server-side HTTP Sessions** (`JSESSIONID` cookie marked `HttpOnly` and `SameSite=Lax`).
   - **Why sessions instead of JWT here?** Because when a student previews a PDF in an `<iframe>`, displays an image in an `<img>`, or clicks a download link `<a href="/api/notes/5/download">`, the browser automatically attaches the secure session cookie—no secret tokens leaked in URLs!

3. **Role-Based Access Control (RBAC)**
   - **`STUDENT`**: Register, log in, upload notes, search/preview/download, rate/review, create & fulfill note requests, edit own profile, delete own notes.
   - **`ADMIN`**: Everything a student can do, **plus** manage all users (activate/deactivate), moderate/delete any note, manage subjects, and view platform statistics via `/api/admin/**`.

4. **Upload Security & Validation**
   - **Allowed file types only**: `.pdf`, `.jpg`, `.jpeg`, `.png`, `.webp`.
   - **Double validation**: We check both the file extension **and** the real file header bytes (magic bytes) so nobody can rename a dangerous `.exe` file to `.pdf`.
   - **Size limit**: Max **10 MB** per file (configurable in `application.properties`).
   - **Safe filenames**: Uploaded files are renamed to a random UUID (e.g., `a3f9c2...pdf`) before saving on disk, preventing path traversal attacks (`../../`).
   - **Safe serving**: Files are stored outside the public `static/` folder and streamed only through a secure backend controller after checking authentication.

5. **Backend Input Validation & Error Handling**
   - Bean Validation (`@Valid`, `@NotBlank`, `@Email`, `@Size`, `@Min`, `@Max`) checks every form submission.
   - A global `@RestControllerAdvice` exception handler returns clean, friendly JSON error messages instead of ugly Java stack traces.

---

## 5. Smart Duplicate Notes Detection (SHA-256)

Every file has bytes. When we run the **SHA-256 algorithm** on those bytes, it produces a unique 64-character fingerprint (hash).

```mermaid
flowchart TD
    A["Student selects a PDF or image & clicks Upload"] --> B["Backend validates file type & size"]
    B -->|Invalid| X["Return friendly 400 error message"]
    B -->|Valid| C["Compute SHA-256 hash of file bytes"]
    C --> D{"Does this file_hash already exist in `notes` table?"}
    D -->|Yes| E["Reject upload (HTTP 409 Conflict)\nShow existing note title, uploader & link to view it"]
    D -->|No| F["Save file with UUID name to ./uploads/notes/"]
    F --> G["Insert note record into MySQL with file_hash"]
    G --> H["Award +10 contribution points to uploader"]
    H --> I["Return 201 Created + Note details"]
```

- **Even if two students rename the same PDF** (`DBMS_Unit1.pdf` and `notes_final_v2.pdf`), its SHA-256 hash is **identical**, so NoteNest catches the duplicate instantly!
- The database also enforces a `UNIQUE` constraint on `notes.file_hash` as a second layer of safety.

---

## 6. Contribution Score System

Students earn points for helping classmates:

| Action | Points Earned |
|---|---|
| Upload a unique note | **+10 points** |
| Fulfill a classmate's note request | **+5 bonus points** |
| Receive a rating/review on your note | **+3 points** |
| Another student downloads your note | **+2 points** (once per unique user per note) |

This score appears on the student's **Profile Page**, **Dashboard**, and **Leaderboard**!

---

## 7. API Structure Overview

All data APIs start with `/api/`:

| Group | Base Path | Access | Purpose |
|---|---|---|---|
| Auth | `/api/auth` | Public / Logged-in | Register, login, logout, check current user (`/me`) |
| Subjects | `/api/subjects` | Public read / Admin write | List subjects by semester, add/edit/delete subjects |
| Notes | `/api/notes` | Logged-in (public browse optional) | Upload, search/filter, preview, download, delete own |
| Ratings | `/api/notes/{noteId}/ratings` | Logged-in | Add/update rating & review, list reviews |
| Requests | `/api/requests` | Logged-in | Create request, list requests, mark fulfilled |
| Users | `/api/users` | Logged-in | View profile, update bio/semester, leaderboard |
| Admin | `/api/admin` | `ROLE_ADMIN` only | Dashboard stats, manage users, moderate notes |

---

## 8. Development Roadmap (Step-by-Step)

We will build NoteNest carefully in **6 clear phases**, verifying each step as we go:

1. **Phase 1 (Current):** Project architecture, folder structure, database schema & starter docs.
2. **Phase 2:** Spring Boot project setup (`pom.xml`, Maven Wrapper, `application.properties`, MySQL connection, entities, repositories, startup seed data).
3. **Phase 3:** Security & Authentication (Spring Security, BCrypt, registration, login, logout, role protection, global error handler).
4. **Phase 4:** Core Backend APIs (file upload + SHA-256 duplicate detection, search/filter, preview/download streaming, ratings/reviews, note requests, contribution score, admin APIs).
5. **Phase 5:** Complete Purple & White Responsive Frontend (Landing/Dashboard, Login, Register, Upload, Note Preview & Reviews, Requests, Profile/Leaderboard, Admin Panel).
6. **Phase 6:** Testing, bug fixing, compilation check, GitHub readiness, and free deployment guide (Render/Railway + cloud MySQL).

---

## 9. Deployment Strategy (Planned for Phase 6)

- **Code Hosting:** GitHub repository (with `.gitignore` hiding secrets and local uploads).
- **App Hosting (Free/Starter options):** Render (via `Dockerfile`) or Railway.
- **Database Hosting (Free tier options):** Aiven for MySQL or TiDB Cloud (MySQL-compatible), configured using environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- **Uploads Folder Note:** Free cloud containers have temporary disk storage on restart; `app.upload.dir` will be configurable via an environment variable so you can attach a persistent volume (or swap to cloud storage like Cloudinary/S3 later) without changing business logic.
