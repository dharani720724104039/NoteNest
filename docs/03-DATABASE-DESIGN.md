# NoteNest — Database Design (MySQL 8.0)

Database Name: **`notenest_db`**  
Character Set: **`utf8mb4`** (supports emojis, symbols, and international names cleanly)

---

## 1. Visual ER Diagram (How the 6 Tables Connect)

```mermaid
erDiagram
    USERS ||--o{ NOTES : "uploads"
    USERS ||--o{ RATINGS : "writes"
    USERS ||--o{ NOTE_REQUESTS : "requests"
    USERS ||--o{ DOWNLOADS : "performs"

    SUBJECTS ||--o{ NOTES : "categorizes"
    SUBJECTS ||--o{ NOTE_REQUESTS : "categorizes"

    NOTES ||--o{ RATINGS : "receives"
    NOTES ||--o{ DOWNLOADS : "tracks"
    NOTES ||--o| NOTE_REQUESTS : "fulfills"

    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        ENUM role "STUDENT, ADMIN"
        VARCHAR department
        INT semester
        VARCHAR bio
        INT contribution_score
        BOOLEAN is_active
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    SUBJECTS {
        BIGINT id PK
        VARCHAR name
        VARCHAR code UK
        INT semester
        VARCHAR department
        VARCHAR description
        TIMESTAMP created_at
    }

    NOTES {
        BIGINT id PK
        VARCHAR title
        TEXT description
        VARCHAR topic
        INT semester
        BIGINT subject_id FK
        BIGINT uploader_id FK
        ENUM note_type "PDF, HANDWRITTEN"
        VARCHAR original_filename
        VARCHAR stored_filename UK
        VARCHAR file_path
        VARCHAR mime_type
        BIGINT file_size
        CHAR_64 file_hash UK
        INT download_count
        DECIMAL average_rating
        INT rating_count
        ENUM status "ACTIVE, HIDDEN"
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    RATINGS {
        BIGINT id PK
        BIGINT note_id FK
        BIGINT user_id FK
        TINYINT stars "1 to 5"
        TEXT review_text
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    NOTE_REQUESTS {
        BIGINT id PK
        BIGINT requester_id FK
        BIGINT subject_id FK
        VARCHAR title
        VARCHAR topic
        INT semester
        TEXT description
        ENUM status "OPEN, FULFILLED, CLOSED"
        BIGINT fulfilled_note_id FK
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    DOWNLOADS {
        BIGINT id PK
        BIGINT note_id FK
        BIGINT user_id FK
        TIMESTAMP downloaded_at
    }
```

---

## 2. Table-by-Table Explanation (Simple Language)

### Table 1: `users`
Stores every registered student and admin.
- **`id`**: Auto-increment unique number for each user (Primary Key).
- **`full_name`**: Display name (e.g., `Priya Sharma`).
- **`email`**: Must be unique (`UNIQUE`), used to log in.
- **`password_hash`**: Scrambled BCrypt password (never plain text!).
- **`role`**: Either `'STUDENT'` or `'ADMIN'`.
- **`department`**: e.g., `Computer Science`, `ECE`, `Mechanical`.
- **`semester`**: Current semester `1` to `8`.
- **`bio`**: Optional short intro shown on the profile page.
- **`contribution_score`**: Total points earned by uploading, getting downloads/ratings, and fulfilling requests.
- **`is_active`**: Lets admins temporarily disable an account without deleting their historical notes.

---

### Table 2: `subjects`
Stores college subjects so students can filter notes cleanly instead of typing messy spellings like `"dbms"` vs `"D.B.M.S."`.
- **`id`**: Primary Key.
- **`name`**: e.g., `Database Management Systems`.
- **`code`**: Unique short code, e.g., `CS301`.
- **`semester`**: `1` to `8`.
- **`department`**: e.g., `Computer Science`.
- **`description`**: Short summary of the subject.

---

### Table 3: `notes`
Stores details (metadata) of every uploaded PDF or handwritten note image.  
*(The actual file bytes live on disk in `uploads/notes/` so MySQL stays fast and small!)*
- **`title`**: e.g., `Unit 2 - Normalization Complete Notes`.
- **`topic`**: Specific topic keyword for fast searching, e.g., `BCNF, 3NF, Functional Dependency`.
- **`semester`**: `1` to `8`.
- **`subject_id`**: Links to `subjects.id`.
- **`uploader_id`**: Links to `users.id`.
- **`note_type`**: `'PDF'` or `'HANDWRITTEN'`.
- **`original_filename`**: The name the student had on their laptop (for display/download).
- **`stored_filename`**: Safe random UUID filename stored on disk (prevents overwrites & attacks).
- **`file_path`**: Relative path on disk (e.g., `notes/<uuid>.pdf`).
- **`mime_type`**: `application/pdf`, `image/jpeg`, `image/png`, or `image/webp`.
- **`file_size`**: Size in bytes (max `10,485,760` = 10 MB).
- **`file_hash`**: **64-character SHA-256 fingerprint (`UNIQUE`)** — this is what powers instant **duplicate notes detection**!
- **`download_count`**: Cached count of total downloads for fast dashboard display.
- **`average_rating` & `rating_count`**: Cached rating stats (e.g., `4.50` from `12` reviews) so cards load instantly.
- **`status`**: `'ACTIVE'` (visible to everyone) or `'HIDDEN'` (hidden by Admin).

---

### Table 4: `ratings`
Stores student star ratings and written reviews for notes.
- **`note_id`** + **`user_id`**: Have a **`UNIQUE` pair constraint** — a student can leave **one review per note** (and edit it anytime instead of spamming 50 ratings).
- **`stars`**: Checked to be between `1` and `5`.
- **`review_text`**: Optional comment like *"Super neat handwriting, helped me pass my exam!"*.

---

### Table 5: `note_requests`
Stores requests when a student cannot find a study material they need.
- **`requester_id`**: Who asked for the note.
- **`subject_id`**: Which subject it belongs to.
- **`title`**, **`topic`**, **`semester`**, **`description`**: Details of what's missing.
- **`status`**: `'OPEN'`, `'FULFILLED'`, or `'CLOSED'`.
- **`fulfilled_note_id`**: When another student uploads the requested note, this links directly to that note!

---

### Table 6: `downloads`
Logs every download event.
- **`note_id`**, **`user_id`**, **`downloaded_at`**.
- **Why keep this table separately?**
  1. Powers accurate download history on a student's profile.
  2. Prevents cheating on contribution scores (uploader earns +2 pts only once per unique student downloading the note).
  3. Gives Admins useful analytics (e.g., downloads this week / most popular notes).

---

## 3. Quick Glossary of Database Terms

- **Primary Key (`PK`)**: Unique ID for every row in a table (like a student roll number).
- **Foreign Key (`FK`)**: A column that points to a row in another table (like `notes.uploader_id` pointing to `users.id`).
- **Unique Key (`UK`)**: Guarantees no two rows have the same value (used for `users.email`, `subjects.code`, `notes.file_hash`).
- **Index**: Like a book's index at the back—makes searching by `subject`, `semester`, `topic`, and `file_hash` super fast!
- **CHECK Constraint**: Safety rule enforced directly by MySQL (e.g., `stars` must be 1–5, `semester` must be 1–8).

---

## 4. Example Queries (Preview of What Spring Boot Will Run)

```sql
-- 1. Check for duplicate file before saving
SELECT id, title, uploader_id FROM notes WHERE file_hash = ?;

-- 2. Search notes by subject, semester, and keyword
SELECT * FROM notes
WHERE status = 'ACTIVE'
  AND semester = 4
  AND subject_id = 3
  AND (title LIKE '%normalization%' OR topic LIKE '%normalization%')
ORDER BY created_at DESC;

-- 3. Top 10 contributing students (Leaderboard)
SELECT full_name, department, semester, contribution_score
FROM users
WHERE is_active = TRUE AND role = 'STUDENT'
ORDER BY contribution_score DESC
LIMIT 10;
```

---

## 5. Exact SQL Files Ready to Inspect

- Schema script: [schema.sql](../database/schema.sql)
- Sample subjects script: [seed.sql](../database/seed.sql)
