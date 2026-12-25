package com.notenest.dto.note;

import com.notenest.entity.Note;

import java.time.Instant;

/**
 * Returned inside the 409 Conflict payload when a duplicate SHA-256 file is detected.
 * Exposes only non-sensitive info so the uploader can jump to the existing note.
 */
public class DuplicateNoteResponse {

    private final Long existingNoteId;
    private final String title;
    private final String subjectName;
    private final String uploaderName;
    private final Instant uploadedAt;

    public DuplicateNoteResponse(Long existingNoteId, String title, String subjectName,
                                 String uploaderName, Instant uploadedAt) {
        this.existingNoteId = existingNoteId;
        this.title = title;
        this.subjectName = subjectName;
        this.uploaderName = uploaderName;
        this.uploadedAt = uploadedAt;
    }

    public static DuplicateNoteResponse from(Note note) {
        return new DuplicateNoteResponse(
                note.getId(),
                note.getTitle(),
                note.getSubject().getName(),
                note.getUploader().getFullName(),
                note.getCreatedAt()
        );
    }

    public Long getExistingNoteId() { return existingNoteId; }
    public String getTitle() { return title; }
    public String getSubjectName() { return subjectName; }
    public String getUploaderName() { return uploaderName; }
    public Instant getUploadedAt() { return uploadedAt; }
}
