package com.notenest.repository;

import com.notenest.entity.Download;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DownloadRepository extends JpaRepository<Download, Long> {

    /**
     * Prevents duplicate downloads by the same user from earning repeated contribution points.
     */
    boolean existsByNoteIdAndUserId(Long noteId, Long userId);

    Page<Download> findByUserIdOrderByDownloadedAtDesc(Long userId, Pageable pageable);

    long countByNoteId(Long noteId);

    long countByUserId(Long userId);

    /**
 * Deletes download history associated with a note.
 */
void deleteByNoteId(Long noteId);
}
