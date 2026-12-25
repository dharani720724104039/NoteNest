package com.notenest.dto.rating;

import com.notenest.entity.Rating;

import java.time.Instant;

/**
 * Safe review DTO — never exposes the reviewer's email or password hash.
 */
public class RatingResponse {

    private final Long id;
    private final Long noteId;
    private final Long userId;
    private final String userName;
    private final int stars;
    private final String reviewText;
    private final Instant createdAt;
    private final Instant updatedAt;

    public RatingResponse(Long id, Long noteId, Long userId, String userName,
                          int stars, String reviewText, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.noteId = noteId;
        this.userId = userId;
        this.userName = userName;
        this.stars = stars;
        this.reviewText = reviewText;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static RatingResponse from(Rating rating) {
        return new RatingResponse(
                rating.getId(),
                rating.getNote().getId(),
                rating.getUser().getId(),
                rating.getUser().getFullName(),
                rating.getStars(),
                rating.getReviewText(),
                rating.getCreatedAt(),
                rating.getUpdatedAt()
        );
    }

    public Long getId() { return id; }
    public Long getNoteId() { return noteId; }
    public Long getUserId() { return userId; }
    public String getUserName() { return userName; }
    public int getStars() { return stars; }
    public String getReviewText() { return reviewText; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
