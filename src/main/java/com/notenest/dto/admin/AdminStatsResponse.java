package com.notenest.dto.admin;

public class AdminStatsResponse {

    private final long totalUsers;
    private final long activeUsers;
    private final long totalStudents;
    private final long totalNotes;
    private final long activeNotes;
    private final long hiddenNotes;
    private final long totalSubjects;
    private final long totalDownloads;
    private final long openRequests;

    public AdminStatsResponse(long totalUsers, long activeUsers, long totalStudents,
                              long totalNotes, long activeNotes, long hiddenNotes,
                              long totalSubjects, long totalDownloads, long openRequests) {
        this.totalUsers = totalUsers;
        this.activeUsers = activeUsers;
        this.totalStudents = totalStudents;
        this.totalNotes = totalNotes;
        this.activeNotes = activeNotes;
        this.hiddenNotes = hiddenNotes;
        this.totalSubjects = totalSubjects;
        this.totalDownloads = totalDownloads;
        this.openRequests = openRequests;
    }

    public long getTotalUsers() { return totalUsers; }
    public long getActiveUsers() { return activeUsers; }
    public long getTotalStudents() { return totalStudents; }
    public long getTotalNotes() { return totalNotes; }
    public long getActiveNotes() { return activeNotes; }
    public long getHiddenNotes() { return hiddenNotes; }
    public long getTotalSubjects() { return totalSubjects; }
    public long getTotalDownloads() { return totalDownloads; }
    public long getOpenRequests() { return openRequests; }
}
