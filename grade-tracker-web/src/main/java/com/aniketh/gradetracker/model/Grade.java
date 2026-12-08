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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.Objects;

/**
 * One subject mark for one student.
 *
 * A student can have at most one mark per subject. Saving the same subject
 * again is handled as an update by the service layer, not as a duplicate row.
 *
 * Each grade automatically belongs to the same account as its student.
 */
@Entity
@Table(
        name = "grades",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_grades_student_subject",
                        columnNames = {"student_id", "subject_name"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_grades_student",
                        columnList = "student_id"
                )
        }
)
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * student_id now references Student.id, the internal Long primary key.
     *
     * The visible academic ID such as CS101 remains in
     * Student.studentId and is unique inside one user's account.
     */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @NotNull(message = "Student is required")
    private Student student;

    @Column(name = "subject_name", length = 60, nullable = false)
    @NotBlank(message = "Subject name is required")
    @Size(
            max = 60,
            message = "Subject name can be at most 60 characters"
    )
    private String subjectName;

    @Column(name = "marks", nullable = false)
    @DecimalMin(
            value = "0.0",
            message = "Marks cannot be less than 0"
    )
    @DecimalMax(
            value = "100.0",
            message = "Marks cannot be more than 100"
    )
    private double marks;

    protected Grade() {
    }

    public Grade(Student student, String subjectName, double marks) {
        this.student = student;
        this.subjectName = cleanSubject(subjectName);
        this.marks = marks;
    }

    public Long getId() {
        return id;
    }

    /**
     * Retained for JPA, tests and Vaadin grid compatibility.
     * Application code normally should not change a generated ID.
     */
    public void setId(Long id) {
        this.id = id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = cleanSubject(subjectName);
    }

    public double getMarks() {
        return marks;
    }

    public void setMarks(double marks) {
        this.marks = marks;
    }

    private static String cleanSubject(String value) {
        if (value == null) {
            return null;
        }

        return value.trim().replaceAll("\\s+", " ");
    }

    /**
     * A persisted grade is identified by its generated database ID.
     *
     * Unsaved grades are intentionally not considered equal, preventing two
     * new grid rows from being treated as the same record before persistence.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof Grade grade)) {
            return false;
        }

        return id != null
                && grade.id != null
                && Objects.equals(id, grade.id);
    }

    @Override
    public int hashCode() {
        return id == null
                ? System.identityHashCode(this)
                : Objects.hashCode(id);
    }

    @Override
    public String toString() {
        String studentId = student == null
                ? "No student"
                : student.getStudentId();

        return studentId + " - " + subjectName + ": " + marks;
    }
}
