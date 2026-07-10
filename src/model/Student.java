package model;

import java.util.Arrays;

/**
 * Represents a student with ID, name, and marks for five subjects.
 * Computed fields (total, average, grade, etc.) are derived via {@link GradeCalculator}.
 */
public class Student {

    public static final String[] SUBJECTS = {
        "Mathematics", "Science", "English", "History", "Computer"
    };

    public static final double MAX_MARKS_PER_SUBJECT = 100.0;
    public static final double MAX_TOTAL = SUBJECTS.length * MAX_MARKS_PER_SUBJECT;

    private String studentId;
    private String name;
    private double[] marks; // one mark per subject

    public Student(String studentId, String name, double[] marks) {
        this.studentId = studentId;
        this.name = name;
        this.marks = Arrays.copyOf(marks, SUBJECTS.length);
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double[] getMarks() {
        return Arrays.copyOf(marks, marks.length);
    }

    public void setMarks(double[] marks) {
        this.marks = Arrays.copyOf(marks, SUBJECTS.length);
    }

    public double getMark(int index) {
        return marks[index];
    }

    public double getTotal() {
        return GradeCalculator.total(marks);
    }

    public double getAverage() {
        return GradeCalculator.average(marks);
    }

    public double getPercentage() {
        return GradeCalculator.percentage(marks);
    }

    public double getHighest() {
        return GradeCalculator.highest(marks);
    }

    public double getLowest() {
        return GradeCalculator.lowest(marks);
    }

    public String getGrade() {
        return GradeCalculator.grade(getPercentage());
    }

    public String getStatus() {
        return GradeCalculator.status(getPercentage());
    }

    @Override
    public String toString() {
        return studentId + " - " + name;
    }
}
