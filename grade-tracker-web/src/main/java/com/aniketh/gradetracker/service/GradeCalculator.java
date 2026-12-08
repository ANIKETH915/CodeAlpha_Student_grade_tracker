package com.aniketh.gradetracker.service;

/**
 * Pure calculation helpers (no database, no Spring).
 * Same 7 method names and same cutoffs as the Swing version's util.GradeCalculator.
 * Every mark is out of 100.
 */
public final class GradeCalculator {

    /** A student passes if percentage is at least this value. */
    public static final double PASS_PERCENTAGE = 40.0;

    /** Maximum marks of one subject. */
    public static final double MAX_MARKS_PER_SUBJECT = 100.0;

    private GradeCalculator() {
        // utility class, no objects
    }

    public static double total(double[] marks) {
        if (marks == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (double m : marks) {
            sum += m;
        }
        return sum;
    }

    public static double average(double[] marks) {
        if (marks == null || marks.length == 0) {
            return 0.0;
        }
        return total(marks) / marks.length;
    }

    public static double percentage(double[] marks) {
        if (marks == null || marks.length == 0) {
            return 0.0;
        }
        double maxTotal = marks.length * MAX_MARKS_PER_SUBJECT;
        return (total(marks) / maxTotal) * 100.0;
    }

    public static double highest(double[] marks) {
        if (marks == null || marks.length == 0) {
            return 0.0;
        }
        double max = marks[0];
        for (double m : marks) {
            if (m > max) {
                max = m;
            }
        }
        return max;
    }

    public static double lowest(double[] marks) {
        if (marks == null || marks.length == 0) {
            return 0.0;
        }
        double min = marks[0];
        for (double m : marks) {
            if (m < min) {
                min = m;
            }
        }
        return min;
    }

    public static String grade(double percentage) {
        if (percentage >= 90) return "A+";
        if (percentage >= 80) return "A";
        if (percentage >= 70) return "B+";
        if (percentage >= 60) return "B";
        if (percentage >= 50) return "C";
        if (percentage >= 40) return "D";
        return "F";
    }

    public static String status(double percentage) {
        return percentage >= PASS_PERCENTAGE ? "Pass" : "Fail";
    }
}
