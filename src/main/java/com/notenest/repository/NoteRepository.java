package com.notenest.repository;

import com.notenest.entity.Note;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.NoteType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    // Used for SHA-256 duplicate detection before saving a file
    Optional<Note> findByFileHash(String fileHash);

    boolean existsByFileHash(String fileHash);

    // Dashboard: recently uploaded active notes
    Page<Note> findByStatusOrderByCreatedAtDesc(NoteStatus status, Pageable pageable);

    // Profile: notes uploaded by a specific student
    List<Note> findByUploaderIdOrderByCreatedAtDesc(Long uploaderId);

    // Admin: all notes (active and hidden)
    Page<Note> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(NoteStatus status);

    long countByUploaderId(Long uploaderId);

    // Flexible search & filter for active notes by subject, semester, noteType, and keyword
    @Query("""
            SELECT n FROM Note n
            JOIN n.subject s
            WHERE n.status = :status
              AND (:subjectId IS NULL OR s.id = :subjectId)
              AND (:semester IS NULL OR n.semester = :semester)
              AND (:noteType IS NULL OR n.noteType = :noteType)
              AND (
                  :keyword IS NULL OR :keyword = '' OR
                  LOWER(n.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                  LOWER(n.topic) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                  LOWER(COALESCE(n.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                  LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                  LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY n.createdAt DESC
            """)
    Page<Note> searchNotes(
            @Param("status") NoteStatus status,
            @Param("subjectId") Long subjectId,
            @Param("semester") Integer semester,
            @Param("noteType") NoteType noteType,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
