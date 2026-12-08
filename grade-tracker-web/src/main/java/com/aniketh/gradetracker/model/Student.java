package com.aniketh.gradetracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A student belongs to exactly one registered user.
 *
 * studentId is still the visible academic ID, for example "CS101".
 * It is unique only inside one user's account, so two different users can both
 * have a student with ID "CS101" without conflict.
 */
@Entity
@Table(
        name = "students",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_students_owner_student_id",
                        columnNames = {"owner_id", "student_id"}
                )
        },
        indexes = {
                @Index(name = "idx_students_owner", columnList = "owner_id"),
                @Index(name = "idx_students_owner_name", columnList = "owner_id, student_name")
        }
)
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Owner of this student's records.
     * Fetch is EAGER because the app runs with open-in-view=false.
     */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, updatable = false)
    @NotNull(message = "Owner is required")
    private AppUser owner;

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

    protected Student() {
    }

    public Student(AppUser owner, String studentId, String studentName) {
        this.owner = owner;
        this.studentId = cleanId(studentId);
        this.studentName = cleanName(studentName);
    }

    @PrePersist
    void onCreate() {
        studentId = cleanId(studentId);
        studentName = cleanName(studentName);

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    void onUpdate() {
        studentName = cleanName(studentName);
    }

    public Long getId() {
        return id;
    }

    public AppUser getOwner() {
        return owner;
    }

    public void setOwner(AppUser owner) {
        this.owner = owner;
    }

    public String getStudentId() {
        return studentId;
    }

    /**
     * Kept for Vaadin Binder / old code compatibility.
     * In normal app flow the student ID should not change after creation.
     */
    public void setStudentId(String studentId) {
        this.studentId = cleanId(studentId);
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = cleanName(studentName);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    private static String cleanId(String value) {
        return value == null ? null : value.trim();
    }

    private static String cleanName(String value) {
        return value == null ? null : value.trim().replaceAll("\\s+", " ");
    }

    /**
     * Saved students are identified by their database id.
     * Unsaved students fall back to owner + visible student ID.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Student student)) {
            return false;
        }

        if (id != null && student.id != null) {
            return Objects.equals(id, student.id);
        }

        Long ownerId = owner == null ? null : owner.getId();
        Long otherOwnerId = student.owner == null ? null : student.owner.getId();

        return Objects.equals(ownerId, otherOwnerId)
                && studentId != null
                && student.studentId != null
                && studentId.equalsIgnoreCase(student.studentId);
    }

    @Override
    public int hashCode() {
        if (id != null) {
            return Objects.hashCode(id);
        }

        Long ownerId = owner == null ? null : owner.getId();
        return Objects.hash(
                ownerId,
                studentId == null ? null : studentId.toLowerCase()
        );
    }

    @Override
    public String toString() {
        return studentId + " - " + studentName;
    }
}
