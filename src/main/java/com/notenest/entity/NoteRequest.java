package com.notenest.entity;

import com.notenest.entity.enums.RequestStatus;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * Maps to the "note_requests" table in MySQL.
 * Allows students to ask classmates for missing study materials.
 */
@Entity
@Table(
        name = "note_requests",
        indexes = {
                @Index(name = "idx_requests_status_created", columnList = "status, created_at"),
                @Index(name = "idx_requests_subject", columnList = "subject_id"),
                @Index(name = "idx_requests_requester", columnList = "requester_id")
        }
)
public class NoteRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false, foreignKey = @ForeignKey(name = "fk_requests_requester"))
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false, foreignKey = @ForeignKey(name = "fk_requests_subject"))
    private Subject subject;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "topic", nullable = false, length = 160)
    private String topic;

    @Column(name = "semester", nullable = false)
    private int semester;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RequestStatus status = RequestStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fulfilled_note_id", foreignKey = @ForeignKey(name = "fk_requests_fulfilled_note"))
    private Note fulfilledNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public NoteRequest() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getRequester() {
        return requester;
    }

    public void setRequester(User requester) {
        this.requester = requester;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public Note getFulfilledNote() {
        return fulfilledNote;
    }

    public void setFulfilledNote(Note fulfilledNote) {
        this.fulfilledNote = fulfilledNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
