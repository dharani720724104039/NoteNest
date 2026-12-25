package com.notenest.dto.rating;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class RatingRequest {

    @Min(value = 1, message = "Rating must be between 1 and 5 stars.")
    @Max(value = 5, message = "Rating must be between 1 and 5 stars.")
    private int stars;

    @Size(max = 1000, message = "Review must be 1000 characters or fewer.")
    private String reviewText;

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = stars;
    }

    public String getReviewText() {
        return reviewText;
    }

    public void setReviewText(String reviewText) {
        this.reviewText = reviewText;
    }
}
