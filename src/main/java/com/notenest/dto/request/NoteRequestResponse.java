package com.notenest.dto.request;

import com.notenest.entity.NoteRequest;
import com.notenest.entity.enums.RequestStatus;

import java.time.Instant;

/**
 * Safe note request DTO — exposes requester name only (no email/password hash).
 */
public class NoteRequestResponse {

    private final Long id;
    private final Long requesterId;
    private final String requesterName;
    private final Long subjectId;
    private final String subjectName;
    private final String subjectCode;
    private final String title;
    private final String topic;
    private final int semester;
    private final String description;
    private final RequestStatus status;
    private final Long fulfilledNoteId;
    private final String fulfilledNoteTitle;
    private final Instant createdAt;
    private final Instant updatedAt;

    public NoteRequestResponse(Long id, Long requesterId, String requesterName,
                               Long subjectId, String subjectName, String subjectCode,
                               String title, String topic, int semester, String description,
                               RequestStatus status, Long fulfilledNoteId, String fulfilledNoteTitle,
                               Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.requesterId = requesterId;
        this.requesterName = requesterName;
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.subjectCode = subjectCode;
        this.title = title;
        this.topic = topic;
        this.semester = semester;
        this.description = description;
        this.status = status;
        this.fulfilledNoteId = fulfilledNoteId;
        this.fulfilledNoteTitle = fulfilledNoteTitle;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static NoteRequestResponse from(NoteRequest req) {
        return new NoteRequestResponse(
                req.getId(),
                req.getRequester().getId(),
                req.getRequester().getFullName(),
                req.getSubject().getId(),
                req.getSubject().getName(),
                req.getSubject().getCode(),
                req.getTitle(),
                req.getTopic(),
                req.getSemester(),
                req.getDescription(),
                req.getStatus(),
                req.getFulfilledNote() != null ? req.getFulfilledNote().getId() : null,
                req.getFulfilledNote() != null ? req.getFulfilledNote().getTitle() : null,
                req.getCreatedAt(),
                req.getUpdatedAt()
        );
    }

    public Long getId() { return id; }
    public Long getRequesterId() { return requesterId; }
    public String getRequesterName() { return requesterName; }
    public Long getSubjectId() { return subjectId; }
    public String getSubjectName() { return subjectName; }
    public String getSubjectCode() { return subjectCode; }
    public String getTitle() { return title; }
    public String getTopic() { return topic; }
    public int getSemester() { return semester; }
    public String getDescription() { return description; }
    public RequestStatus getStatus() { return status; }
    public Long getFulfilledNoteId() { return fulfilledNoteId; }
    public String getFulfilledNoteTitle() { return fulfilledNoteTitle; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
