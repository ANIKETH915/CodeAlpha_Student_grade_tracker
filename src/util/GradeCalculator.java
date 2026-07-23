package util;

/**
 * Grade calculation utilities (total, average, percentage, letter grade, status).
 */
public final class GradeCalculator {

    private GradeCalculator() {
    }

    public static double total(double[] marks) {
        double sum = 0.0;
        for (double mark : marks) {
            sum += mark;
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
        double maxTotal = marks.length * Constants.MAX_MARKS_PER_SUBJECT;
        return (total(marks) / maxTotal) * 100.0;
    }

    public static double highest(double[] marks) {
        if (marks == null || marks.length == 0) {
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
        if (marks == null || marks.length == 0) {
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
        return percentage >= Constants.PASS_PERCENTAGE ? "Pass" : "Fail";
    }
}
