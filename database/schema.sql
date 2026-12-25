-- ============================================================
-- NoteNest - Smart Notes Exchange Platform
-- Database Schema (MySQL 8.0+)
-- ============================================================

CREATE DATABASE IF NOT EXISTS notenest_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE notenest_db;

-- 1. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name          VARCHAR(100) NOT NULL,
    email              VARCHAR(150) NOT NULL,
    password_hash      VARCHAR(255) NOT NULL,
    role               ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    department         VARCHAR(100) NOT NULL DEFAULT 'Computer Science',
    semester           INT NOT NULL DEFAULT 1,
    bio                VARCHAR(300) NULL,
    contribution_score INT NOT NULL DEFAULT 0,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_semester CHECK (semester BETWEEN 1 AND 8),
    CONSTRAINT chk_users_score CHECK (contribution_score >= 0),
    INDEX idx_users_role (role),
    INDEX idx_users_score (contribution_score DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. SUBJECTS TABLE
CREATE TABLE IF NOT EXISTS subjects (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    code        VARCHAR(20) NOT NULL,
    semester    INT NOT NULL,
    department  VARCHAR(100) NOT NULL DEFAULT 'Computer Science',
    description VARCHAR(300) NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_subjects_code UNIQUE (code),
    CONSTRAINT chk_subjects_semester CHECK (semester BETWEEN 1 AND 8),
    INDEX idx_subjects_semester (semester),
    INDEX idx_subjects_department (department)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. NOTES TABLE
CREATE TABLE IF NOT EXISTS notes (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    title             VARCHAR(160) NOT NULL,
    description       TEXT NULL,
    topic             VARCHAR(160) NOT NULL,
    semester          INT NOT NULL,
    subject_id        BIGINT NOT NULL,
    uploader_id       BIGINT NOT NULL,
    note_type         ENUM('PDF', 'HANDWRITTEN') NOT NULL DEFAULT 'PDF',
    original_filename VARCHAR(255) NOT NULL,
    stored_filename   VARCHAR(255) NOT NULL,
    file_path         VARCHAR(500) NOT NULL,
    mime_type         VARCHAR(100) NOT NULL,
    file_size         BIGINT NOT NULL,
    file_hash         CHAR(64) NOT NULL,
    download_count    INT NOT NULL DEFAULT 0,
    average_rating    DECIMAL(3, 2) NOT NULL DEFAULT 0.00,
    rating_count      INT NOT NULL DEFAULT 0,
    status            ENUM('ACTIVE', 'HIDDEN') NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_notes_stored_filename UNIQUE (stored_filename),
    CONSTRAINT uk_notes_file_hash UNIQUE (file_hash),
    CONSTRAINT fk_notes_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_notes_uploader FOREIGN KEY (uploader_id) REFERENCES users(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_notes_semester CHECK (semester BETWEEN 1 AND 8),
    CONSTRAINT chk_notes_file_size CHECK (file_size > 0),
    CONSTRAINT chk_notes_avg_rating CHECK (average_rating BETWEEN 0.00 AND 5.00),

    INDEX idx_notes_subject (subject_id),
    INDEX idx_notes_uploader (uploader_id),
    INDEX idx_notes_semester (semester),
    INDEX idx_notes_status_created (status, created_at DESC),
    INDEX idx_notes_topic (topic)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. RATINGS TABLE
CREATE TABLE IF NOT EXISTS ratings (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    note_id     BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    stars       TINYINT NOT NULL,
    review_text TEXT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_ratings_note_user UNIQUE (note_id, user_id),
    CONSTRAINT fk_ratings_note FOREIGN KEY (note_id) REFERENCES notes(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ratings_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_ratings_stars CHECK (stars BETWEEN 1 AND 5),

    INDEX idx_ratings_note (note_id),
    INDEX idx_ratings_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. NOTE REQUESTS TABLE
CREATE TABLE IF NOT EXISTS note_requests (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    requester_id      BIGINT NOT NULL,
    subject_id        BIGINT NOT NULL,
    title             VARCHAR(160) NOT NULL,
    topic             VARCHAR(160) NOT NULL,
    semester          INT NOT NULL,
    description       TEXT NULL,
    status            ENUM('OPEN', 'FULFILLED', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    fulfilled_note_id BIGINT NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_requests_requester FOREIGN KEY (requester_id) REFERENCES users(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_requests_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_requests_fulfilled_note FOREIGN KEY (fulfilled_note_id) REFERENCES notes(id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_requests_semester CHECK (semester BETWEEN 1 AND 8),

    INDEX idx_requests_status_created (status, created_at DESC),
    INDEX idx_requests_subject (subject_id),
    INDEX idx_requests_requester (requester_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. DOWNLOADS TABLE
CREATE TABLE IF NOT EXISTS downloads (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    note_id       BIGINT NOT NULL,
    user_id       BIGINT NOT NULL,
    downloaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_downloads_note FOREIGN KEY (note_id) REFERENCES notes(id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_downloads_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE ON UPDATE CASCADE,

    INDEX idx_downloads_note_user (note_id, user_id),
    INDEX idx_downloads_user_time (user_id, downloaded_at DESC),
    INDEX idx_downloads_time (downloaded_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
