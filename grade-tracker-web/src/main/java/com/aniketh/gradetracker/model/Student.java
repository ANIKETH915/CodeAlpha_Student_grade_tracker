package com.aniketh.gradetracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A student. The student ID is a String (same as the Swing version), for example "CS101".
 * Marks are NOT stored here. Each subject mark is one row in the Grade table.
 */
@Entity
@Table(name = "students")
public class Student {

    @Id
    @Column(name = "student_id", length = 20, nullable = false, updatable = false)
    @NotBlank(message = "Student ID is required")
    @Size(max = 20, message = "Student ID can be at most 20 characters")
    private String studentId;

    @Column(name = "student_name", length = 100, nullable = false)
    @NotBlank(message = "Student name is required")
    @Size(max = 100, message = "Name can be at most 100 characters")
    private String studentName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Student() {
    }

    public Student(String studentId, String studentName) {
        this.studentId = studentId;
        this.studentName = studentName;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Two students are the same if their IDs match (needed for Vaadin grids and selections)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student other)) return false;
        return studentId != null && Objects.equals(studentId, other.studentId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(studentId);
    }

    @Override
    public String toString() {
        return studentId + " - " + studentName;
    }
}
