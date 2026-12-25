package com.notenest.dto.user;

import com.notenest.entity.Download;

import java.time.Instant;

public class DownloadHistoryResponse {

    private final Long downloadId;
    private final Long noteId;
    private final String noteTitle;
    private final String subjectName;
    private final String subjectCode;
    private final int semester;
    private final Instant downloadedAt;

    public DownloadHistoryResponse(Long downloadId, Long noteId, String noteTitle,
                                   String subjectName, String subjectCode, int semester,
                                   Instant downloadedAt) {
        this.downloadId = downloadId;
        this.noteId = noteId;
        this.noteTitle = noteTitle;
        this.subjectName = subjectName;
        this.subjectCode = subjectCode;
        this.semester = semester;
        this.downloadedAt = downloadedAt;
    }

    public static DownloadHistoryResponse from(Download download) {
        return new DownloadHistoryResponse(
                download.getId(),
                download.getNote().getId(),
                download.getNote().getTitle(),
                download.getNote().getSubject().getName(),
                download.getNote().getSubject().getCode(),
                download.getNote().getSemester(),
                download.getDownloadedAt()
        );
    }

    public Long getDownloadId() { return downloadId; }
    public Long getNoteId() { return noteId; }
    public String getNoteTitle() { return noteTitle; }
    public String getSubjectName() { return subjectName; }
    public String getSubjectCode() { return subjectCode; }
    public int getSemester() { return semester; }
    public Instant getDownloadedAt() { return downloadedAt; }
}
