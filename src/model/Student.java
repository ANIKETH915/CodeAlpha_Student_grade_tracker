package model;

import java.sql.Timestamp;
import java.util.Arrays;

/**
 * Domain model combining student identity, subject marks, and computed result.
 * Marks array length follows the current subject catalog (display order).
 */
public class Student {

    private String studentId;
    private String studentName;
    private Timestamp createdAt;
    private double[] marks;
    private Result result;
    private int rank;

    public Student() {
        this.marks = new double[0];
    }

    public Student(String studentId, String studentName, double[] marks) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.marks = marks == null ? new double[0] : Arrays.copyOf(marks, marks.length);
        this.result = Result.fromMarks(this.marks);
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
        this.marks = marks == null ? new double[0] : Arrays.copyOf(marks, marks.length);
        this.result = Result.fromMarks(this.marks);
    }

    public double getMark(int index) {
        if (index < 0 || index >= marks.length) {
            return 0;
        }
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


    @Override
    public String toString() {
        return studentId + " - " + studentName;
    }
}
