package com.notenest.dto.subject;

import com.notenest.entity.Subject;
import jakarta.validation.constraints.*;

public class SubjectDto {

    private Long id;

    @NotBlank(message = "Subject name is required.")
    @Size(min = 2, max = 120, message = "Subject name must be between 2 and 120 characters.")
    private String name;

    @NotBlank(message = "Subject code is required.")
    @Size(min = 2, max = 20, message = "Subject code must be between 2 and 20 characters.")
    private String code;

    @Min(value = 1, message = "Semester must be between 1 and 8.")
    @Max(value = 8, message = "Semester must be between 1 and 8.")
    private int semester;

    @NotBlank(message = "Department is required.")
    @Size(max = 100, message = "Department must be 100 characters or fewer.")
    private String department;

    @Size(max = 300, message = "Description must be 300 characters or fewer.")
    private String description;

    public static SubjectDto from(Subject subject) {
        SubjectDto dto = new SubjectDto();
        dto.id = subject.getId();
        dto.name = subject.getName();
        dto.code = subject.getCode();
        dto.semester = subject.getSemester();
        dto.department = subject.getDepartment();
        dto.description = subject.getDescription();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
