package com.notenest.dto.auth;

import com.notenest.entity.User;
import com.notenest.entity.enums.Role;

import java.time.Instant;

/**
 * Safe DTO returned ONLY to the authenticated owner (or ADMIN).
 * NEVER contains passwordHash or internal security details.
 */
public class UserResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final Role role;
    private final String department;
    private final int semester;
    private final String bio;
    private final int contributionScore;
    private final boolean active;
    private final Instant createdAt;

    public UserResponse(Long id, String fullName, String email, Role role,
                        String department, int semester, String bio,
                        int contributionScore, boolean active, Instant createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.department = department;
        this.semester = semester;
        this.bio = bio;
        this.contributionScore = contributionScore;
        this.active = active;
        this.createdAt = createdAt;
    }

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getDepartment(),
                user.getSemester(),
                user.getBio(),
                user.getContributionScore(),
                user.isActive(),
                user.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public String getDepartment() {
        return department;
    }

    public int getSemester() {
        return semester;
    }

    public String getBio() {
        return bio;
    }

    public int getContributionScore() {
        return contributionScore;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
