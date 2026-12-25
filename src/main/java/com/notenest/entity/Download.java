package com.notenest.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Maps to the "downloads" table in MySQL.
 * Records every download so we can track analytics and award
 * contribution points ONLY ONCE per unique user downloading a note.
 */
@Entity
@Table(
        name = "downloads",
        indexes = {
                @Index(name = "idx_downloads_note_user", columnList = "note_id, user_id"),
                @Index(name = "idx_downloads_user_time", columnList = "user_id, downloaded_at"),
                @Index(name = "idx_downloads_time", columnList = "downloaded_at")
        }
)
public class Download {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "note_id", nullable = false, foreignKey = @ForeignKey(name = "fk_downloads_note"))
    private Note note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_downloads_user"))
    private User user;

    @Column(name = "downloaded_at", nullable = false, updatable = false)
    private Instant downloadedAt;

    public Download() {
    }

    public Download(Note note, User user) {
        this.note = note;
        this.user = user;
    }

    @PrePersist
    protected void onCreate() {
        this.downloadedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Note getNote() {
        return note;
    }

    public void setNote(Note note) {
        this.note = note;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Instant getDownloadedAt() {
        return downloadedAt;
    }
}
