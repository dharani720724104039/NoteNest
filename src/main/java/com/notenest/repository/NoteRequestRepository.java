package com.notenest.repository;

import com.notenest.entity.NoteRequest;
import com.notenest.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface NoteRequestRepository extends JpaRepository<NoteRequest, Long> {

    List<NoteRequest> findAllByOrderByCreatedAtDesc();

    List<NoteRequest> findByStatusOrderByCreatedAtDesc(RequestStatus status);

    List<NoteRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);

    long countByStatus(RequestStatus status);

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
