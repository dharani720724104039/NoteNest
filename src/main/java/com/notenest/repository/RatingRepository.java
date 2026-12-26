
package com.notenest.repository;

import com.notenest.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    Optional<Rating> findByNoteIdAndUserId(Long noteId, Long userId);

    boolean existsByNoteIdAndUserId(Long noteId, Long userId);

    List<Rating> findByNoteIdOrderByUpdatedAtDesc(Long noteId);

    int countByNoteId(Long noteId);

    @Query("SELECT COALESCE(AVG(r.stars), 0) FROM Rating r WHERE r.note.id = :noteId")
    double calculateAverageStarsByNoteId(@Param("noteId") Long noteId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Rating r WHERE r.note.id = :noteId")
    void deleteByNoteId(@Param("noteId") Long noteId);
}
