package com.notenest.dto.user;

/**
 * Public leaderboard entry — intentionally excludes email and passwordHash.
 */
public class LeaderboardEntryResponse {

    private final int rank;
    private final Long userId;
    private final String fullName;
    private final String department;
    private final int semester;
    private final int contributionScore;
    private final long notesUploaded;

    public LeaderboardEntryResponse(int rank, Long userId, String fullName, String department,
                                    int semester, int contributionScore, long notesUploaded) {
        this.rank = rank;
        this.userId = userId;
        this.fullName = fullName;
        this.department = department;
        this.semester = semester;
        this.contributionScore = contributionScore;
        this.notesUploaded = notesUploaded;
    }

    public int getRank() { return rank; }
    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getDepartment() { return department; }
    public int getSemester() { return semester; }
    public int getContributionScore() { return contributionScore; }
    public long getNotesUploaded() { return notesUploaded; }
}
