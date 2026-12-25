package com.notenest.dto.request;

import jakarta.validation.constraints.*;

public class NoteRequestCreateDto {

    private Long subjectId;

    @Size(max = 120, message = "Subject name must be 120 characters or fewer.")
    private String customSubjectName;

    @NotBlank(message = "Title is required.")
    @Size(min = 3, max = 160, message = "Title must be between 3 and 160 characters.")
    private String title;

    @NotBlank(message = "Topic is required.")
    @Size(min = 2, max = 160, message = "Topic must be between 2 and 160 characters.")
    private String topic;

    @Min(value = 1, message = "Semester must be between 1 and 8.")
    @Max(value = 8, message = "Semester must be between 1 and 8.")
    private int semester;

    @Size(max = 1000, message = "Description must be 1000 characters or fewer.")
    private String description;

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getCustomSubjectName() { return customSubjectName; }
    public void setCustomSubjectName(String customSubjectName) { this.customSubjectName = customSubjectName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
