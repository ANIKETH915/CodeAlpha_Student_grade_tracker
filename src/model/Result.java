package model;

import util.GradeCalculator;

/**
 * Computed academic result for a student (mapped to student_results).
 */
public class Result {

    private int resultId;
    private String studentId;
    private double total;
    private double average;
    private double percentage;
    private double highestMarks;
    private double lowestMarks;
    private String grade;
    private String status;

    public Result() {
    }

    public static Result fromMarks(double[] marks) {
        Result r = new Result();
        r.total = GradeCalculator.total(marks);
        r.average = GradeCalculator.average(marks);
        r.percentage = GradeCalculator.percentage(marks);
        r.highestMarks = GradeCalculator.highest(marks);
        r.lowestMarks = GradeCalculator.lowest(marks);
        r.grade = GradeCalculator.grade(r.percentage);
        r.status = GradeCalculator.status(r.percentage);
        return r;
    }

    public int getResultId() {
        return resultId;
    }

    public void setResultId(int resultId) {
        this.resultId = resultId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public double getAverage() {
        return average;
    }

    public void setAverage(double average) {
        this.average = average;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }

    public double getHighestMarks() {
        return highestMarks;
    }

    public void setHighestMarks(double highestMarks) {
        this.highestMarks = highestMarks;
    }

    public double getLowestMarks() {
        return lowestMarks;
    }

    public void setLowestMarks(double lowestMarks) {
        this.lowestMarks = lowestMarks;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
