package com.notenest.dto.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProfileUpdateRequest {

    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters.")
    private String fullName;

    @NotBlank(message = "Department is required.")
    @Size(max = 100, message = "Department must be 100 characters or fewer.")
    private String department;

    @Min(value = 1, message = "Semester must be between 1 and 8.")
    @Max(value = 8, message = "Semester must be between 1 and 8.")
    private int semester;

    @Size(max = 300, message = "Bio must be 300 characters or fewer.")
    private String bio;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
