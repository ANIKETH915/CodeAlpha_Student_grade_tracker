package util;

import java.util.List;

/**
 * Validates student form and CSV inputs.
 */
public final class InputValidator {

    private InputValidator() {
    }

    public static void validateStudentId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        if (!id.matches("[A-Za-z0-9_-]{1,20}")) {
            throw new IllegalArgumentException(
                "Student ID: letters, numbers, - or _ only (max 20).");
        }
    }

    public static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name is required.");
        }
        if (!name.matches("[A-Za-z ]{2,100}")) {
            throw new IllegalArgumentException(
                "Name must be 2–100 letters and spaces only.");
        }
    }

    public static void validateSubjectName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Subject name is required.");
        }
        String trimmed = name.trim();
        if (trimmed.length() < 2 || trimmed.length() > 50) {
            throw new IllegalArgumentException("Subject name must be 2–50 characters.");
        }
    }

    public static double parseMark(String raw, String subject) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(subject + " marks are required.");
        }
        try {
            double mark = Double.parseDouble(raw.trim());
            if (mark < 0 || mark > Constants.MAX_MARKS_PER_SUBJECT) {
                throw new IllegalArgumentException(
                    subject + " marks must be between 0 and 100.");
            }
            return mark;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(subject + " marks must be a valid number.");
        }
    }

    public static double[] parseMarks(String[] rawMarks, List<String> subjectNames) {
        if (subjectNames == null || subjectNames.isEmpty()) {
            throw new IllegalArgumentException("No subjects configured. Add subjects in Settings.");
        }
        if (rawMarks == null || rawMarks.length != subjectNames.size()) {
            throw new IllegalArgumentException("All subject marks are required.");
        }
        double[] marks = new double[subjectNames.size()];
        for (int i = 0; i < subjectNames.size(); i++) {
            marks[i] = parseMark(rawMarks[i], subjectNames.get(i));
        }
        return marks;
    }
}
