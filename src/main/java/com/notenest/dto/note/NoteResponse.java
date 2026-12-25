package com.notenest.dto.note;

import com.notenest.entity.Note;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.NoteType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Safe note representation for dashboards, search results, and detail views.
 * Never exposes uploader email, password hash, or internal disk filePath.
 */
public class NoteResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final String topic;
    private final int semester;
    private final Long subjectId;
    private final String subjectName;
    private final String subjectCode;
    private final Long uploaderId;
    private final String uploaderName;
    private final NoteType noteType;
    private final String originalFilename;
    private final String mimeType;
    private final long fileSize;
    private final int downloadCount;
    private final BigDecimal averageRating;
    private final int ratingCount;
    private final NoteStatus status;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final String previewUrl;
    private final String downloadUrl;

    public NoteResponse(Long id, String title, String description, String topic, int semester,
                        Long subjectId, String subjectName, String subjectCode,
                        Long uploaderId, String uploaderName, NoteType noteType,
                        String originalFilename, String mimeType, long fileSize,
                        int downloadCount, BigDecimal averageRating, int ratingCount,
                        NoteStatus status, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.topic = topic;
        this.semester = semester;
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.subjectCode = subjectCode;
        this.uploaderId = uploaderId;
        this.uploaderName = uploaderName;
        this.noteType = noteType;
        this.originalFilename = originalFilename;
        this.mimeType = mimeType;
        this.fileSize = fileSize;
        this.downloadCount = downloadCount;
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.previewUrl = "/api/notes/" + id + "/preview";
        this.downloadUrl = "/api/notes/" + id + "/download";
    }

    public static NoteResponse from(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getDescription(),
                note.getTopic(),
                note.getSemester(),
                note.getSubject().getId(),
                note.getSubject().getName(),
                note.getSubject().getCode(),
                note.getUploader().getId(),
                note.getUploader().getFullName(),
                note.getNoteType(),
                note.getOriginalFilename(),
                note.getMimeType(),
                note.getFileSize(),
                note.getDownloadCount(),
                note.getAverageRating(),
                note.getRatingCount(),
                note.getStatus(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getTopic() { return topic; }
    public int getSemester() { return semester; }
    public Long getSubjectId() { return subjectId; }
    public String getSubjectName() { return subjectName; }
    public String getSubjectCode() { return subjectCode; }
    public Long getUploaderId() { return uploaderId; }
    public String getUploaderName() { return uploaderName; }
    public NoteType getNoteType() { return noteType; }
    public String getOriginalFilename() { return originalFilename; }
    public String getMimeType() { return mimeType; }
    public long getFileSize() { return fileSize; }
    public int getDownloadCount() { return downloadCount; }
    public BigDecimal getAverageRating() { return averageRating; }
    public int getRatingCount() { return ratingCount; }
    public NoteStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getPreviewUrl() { return previewUrl; }
    public String getDownloadUrl() { return downloadUrl; }
}
