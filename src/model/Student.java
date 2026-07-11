package model;

import util.Constants;

import java.sql.Timestamp;
import java.util.Arrays;

/**
 * Domain model combining student identity, subject marks, and computed result.
 */
public class Student {

    private String studentId;
    private String studentName;
    private Timestamp createdAt;
    private double[] marks;
    private Result result;
    private int rank;

    public Student() {
        this.marks = new double[Constants.SUBJECT_COUNT];
    }

    public Student(String studentId, String studentName, double[] marks) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.marks = Arrays.copyOf(marks, Constants.SUBJECT_COUNT);
        this.result = Result.fromMarks(marks);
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

    /** Alias used by UI layers expecting getName(). */
    public String getName() {
        return studentName;
    }

    public void setName(String name) {
        this.studentName = name;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public double[] getMarks() {
        return Arrays.copyOf(marks, marks.length);
    }

    public void setMarks(double[] marks) {
        this.marks = Arrays.copyOf(marks, Constants.SUBJECT_COUNT);
        this.result = Result.fromMarks(this.marks);
    }

    public double getMark(int index) {
        return marks[index];
    }

    public Result getResult() {
        if (result == null) {
            result = Result.fromMarks(marks);
        }
        return result;
    }

    public void setResult(Result result) {
        this.result = result;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public double getTotal() {
        return getResult().getTotal();
    }

    public double getAverage() {
        return getResult().getAverage();
    }

    public double getPercentage() {
        return getResult().getPercentage();
    }

    public double getHighest() {
        return getResult().getHighestMarks();
    }

    public double getLowest() {
        return getResult().getLowestMarks();
    }

    public String getGrade() {
        return getResult().getGrade();
    }

    public String getStatus() {
        return getResult().getStatus();
    }

    public void recalculate() {
        this.result = Result.fromMarks(marks);
    }

    @Override
    public String toString() {
        return studentId + " - " + studentName;
    }
}
