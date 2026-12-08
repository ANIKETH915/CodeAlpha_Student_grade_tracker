package com.aniketh.gradetracker.service;

import java.util.List;

/**
 * Input rules ported from the Swing version's util.InputValidator.
 * Every method throws IllegalArgumentException with a message that can be shown to the user.
 */
public final class InputValidator {

    private InputValidator() {
        // utility class, no objects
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
                    "Name must be 2-100 letters and spaces only.");
        }
    }

    public static void validateSubjectName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Subject name is required.");
        }
        String trimmed = name.trim();
        if (trimmed.length() < 2 || trimmed.length() > 50) {
            throw new IllegalArgumentException("Subject name must be 2-50 characters.");
        }
    }

    public static double parseMark(String raw, String subject) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(subject + " marks are required.");
        }
        double mark;
        try {
            mark = Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(subject + " marks must be a valid number.");
        }
        // "NaN" and "Infinity" parse as numbers in Java, so reject them explicitly
        if (Double.isNaN(mark) || Double.isInfinite(mark)) {
            throw new IllegalArgumentException(subject + " marks must be a valid number.");
        }
        if (mark < 0 || mark > GradeCalculator.MAX_MARKS_PER_SUBJECT) {
            throw new IllegalArgumentException(subject + " marks must be between 0 and 100.");
        }
        return mark;
    }

    public static double[] parseMarks(String[] rawMarks, List<String> subjectNames) {
        if (rawMarks == null || subjectNames == null || rawMarks.length != subjectNames.size()) {
            throw new IllegalArgumentException("Marks do not match the subject list.");
        }
        double[] marks = new double[rawMarks.length];
        for (int i = 0; i < rawMarks.length; i++) {
            marks[i] = parseMark(rawMarks[i], subjectNames.get(i));
        }
        return marks;
    }
}
