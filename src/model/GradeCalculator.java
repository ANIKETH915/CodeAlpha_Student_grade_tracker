package model;

/**
 * Utility class for grade-related calculations.
 * All methods are static; this class is not meant to be instantiated.
 */
public final class GradeCalculator {

    private GradeCalculator() {
        // prevent instantiation
    }

    public static double total(double[] marks) {
        double sum = 0.0;
        for (double mark : marks) {
            sum += mark;
        }
        return sum;
    }

    public static double average(double[] marks) {
        if (marks.length == 0) {
            return 0.0;
        }
        return total(marks) / marks.length;
    }

    public static double percentage(double[] marks) {
        if (Student.MAX_TOTAL == 0) {
            return 0.0;
        }
        return (total(marks) / Student.MAX_TOTAL) * 100.0;
    }

    public static double highest(double[] marks) {
        if (marks.length == 0) {
            return 0.0;
        }
        double max = marks[0];
        for (double mark : marks) {
            if (mark > max) {
                max = mark;
            }
        }
        return max;
    }

    public static double lowest(double[] marks) {
        if (marks.length == 0) {
            return 0.0;
        }
        double min = marks[0];
        for (double mark : marks) {
            if (mark < min) {
                min = mark;
            }
        }
        return min;
    }

    /**
     * Letter grade based on percentage.
     * A+ (>=90), A (>=80), B+ (>=70), B (>=60), C (>=50), D (>=40), F (&lt;40)
     */
    public static String grade(double percentage) {
        if (percentage >= 90) return "A+";
        if (percentage >= 80) return "A";
        if (percentage >= 70) return "B+";
        if (percentage >= 60) return "B";
        if (percentage >= 50) return "C";
        if (percentage >= 40) return "D";
        return "F";
    }

    /** Pass if percentage is at least 40%. */
    public static String status(double percentage) {
        return percentage >= 40.0 ? "Pass" : "Fail";
    }
}
