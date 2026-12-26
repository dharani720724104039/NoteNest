package com.notenest.repository;

import com.notenest.entity.NoteRequest;
import com.notenest.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface NoteRequestRepository extends JpaRepository<NoteRequest, Long> {

    List<NoteRequest> findAllByOrderByCreatedAtDesc();

    List<NoteRequest> findByStatusOrderByCreatedAtDesc(RequestStatus status);

    List<NoteRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);

    long countByStatus(RequestStatus status);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE NoteRequest r SET r.fulfilledNote = NULL, r.status = com.notenest.entity.enums.RequestStatus.OPEN " +
           "WHERE r.fulfilledNote.id = :noteId AND r.status = com.notenest.entity.enums.RequestStatus.FULFILLED")
    void reopenAndUnlinkFulfilledNote(@Param("noteId") Long noteId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE NoteRequest r SET r.fulfilledNote = NULL WHERE r.fulfilledNote.id = :noteId")
    void clearFulfilledNoteByNoteId(@Param("noteId") Long noteId);

    @Query("""
            SELECT r FROM NoteRequest r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:subjectId IS NULL OR r.subject.id = :subjectId)
              AND (:semester IS NULL OR r.semester = :semester)
            ORDER BY r.createdAt DESC
            """)
    List<NoteRequest> filterRequests(
            @Param("status") RequestStatus status,
            @Param("subjectId") Long subjectId,
            @Param("semester") Integer semester
    );
}
