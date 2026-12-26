
package com.notenest.repository;

import com.notenest.entity.Download;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DownloadRepository extends JpaRepository<Download, Long> {

    boolean existsByNoteIdAndUserId(Long noteId, Long userId);

    Page<Download> findByUserIdOrderByDownloadedAtDesc(Long userId, Pageable pageable);

    long countByNoteId(Long noteId);

    long countByUserId(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Download d WHERE d.note.id = :noteId")
    void deleteByNoteId(@Param("noteId") Long noteId);
}
