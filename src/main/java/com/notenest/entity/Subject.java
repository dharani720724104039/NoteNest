package com.notenest.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Maps to the "subjects" table in MySQL.
 * Standardizes college subjects across semesters for clean search & filtering.
 */
@Entity
@Table(
        name = "subjects",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_subjects_code", columnNames = "code")
        },
        indexes = {
                @Index(name = "idx_subjects_semester", columnList = "semester"),
                @Index(name = "idx_subjects_department", columnList = "department")
        }
)
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "semester", nullable = false)
    private int semester;

    @Column(name = "department", nullable = false, length = 100)
    private String department = "Computer Science";

    @Column(name = "description", length = 300)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Subject() {
    }

    public Subject(String name, String code, int semester, String department, String description) {
        this.name = name;
        this.code = code;
        this.semester = semester;
        this.department = department;
        this.description = description;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
        if (this.code != null) {
            this.code = this.code.trim().toUpperCase();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        if (this.code != null) {
            this.code = this.code.trim().toUpperCase();
        }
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
