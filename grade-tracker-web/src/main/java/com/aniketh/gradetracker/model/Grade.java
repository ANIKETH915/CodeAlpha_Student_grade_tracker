package com.aniketh.gradetracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
 * One mark of one student in one subject.
 * Example: student CS101, subject "Maths", marks 87.5
 * A student can have only one row per subject.
 */
@Entity
@Table(
        name = "grades",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_grades_student_subject",
                columnNames = {"student_id", "subject_name"}
        )
)
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // EAGER on purpose: the app runs with open-in-view=false, so a lazy student
    // would throw LazyInitializationException when a Vaadin grid reads it.
    // If the student is deleted, the database deletes their grades automatically.
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @NotNull(message = "Student is required")
    private Student student;

    @Column(name = "subject_name", length = 60, nullable = false)
    @NotBlank(message = "Subject name is required")
    @Size(max = 60, message = "Subject name can be at most 60 characters")
    private String subjectName;

    @Column(name = "marks", nullable = false)
    @DecimalMin(value = "0.0", message = "Marks cannot be less than 0")
    @DecimalMax(value = "100.0", message = "Marks cannot be more than 100")
    private double marks;

    public Grade() {
    }

    public Grade(Student student, String subjectName, double marks) {
        this.student = student;
        this.subjectName = subjectName;
        this.marks = marks;
    }

    public Long getId() {
        return id;
    }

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
        this.subjectName = subjectName;
    }

    public double getMarks() {
        return marks;
    }

    public void setMarks(double marks) {
        this.marks = marks;
    }

    // A saved grade is identified by its database id (needed for Vaadin grids)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Grade other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return subjectName + ": " + marks;
    }
}
