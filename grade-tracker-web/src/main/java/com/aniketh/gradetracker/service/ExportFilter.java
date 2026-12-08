package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.service.GradeService.StudentResult;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Shared export filter.
 *
 * Used by filtered/custom exports so users can export only a selected subset:
 * pass students, failed students, grade A students, percentage range,
 * subject marks greater/less/between, or a name/ID search.
 */
public record ExportFilter(
        String searchText,
        String status,
        Set<String> grades,
        Double percentageMin,
        Double percentageMax,
        String subject,
        String marksCondition,
        Double markValue,
        Double markMin,
        Double markMax
) {

    public static final String ANY = "Any";
    public static final String PASS = "Pass";
    public static final String FAIL = "Fail";
    public static final String NO_MARKS = "No marks";

    public static final String MARK_ANY = "Any mark";
    public static final String MARK_GTE = "Marks ≥";
    public static final String MARK_LTE = "Marks ≤";
    public static final String MARK_EQ = "Marks =";
    public static final String MARK_BETWEEN = "Between";

    public static ExportFilter all() {
        return new ExportFilter(
                "",
                ANY,
                Set.of(),
                null,
                null,
                "",
                MARK_ANY,
                null,
                null,
                null
        );
    }

    public static ExportFilter passedOnly() {
        return new ExportFilter(
                "",
                PASS,
                Set.of(),
                null,
                null,
                "",
                MARK_ANY,
                null,
                null,
                null
        );
    }

    public static ExportFilter failedOnly() {
        return new ExportFilter(
                "",
                FAIL,
                Set.of(),
                null,
                null,
                "",
                MARK_ANY,
                null,
                null,
                null
        );
    }

    public boolean matches(StudentResult result, List<Grade> gradesForStudent) {
        return matchesSearch(result)
                && matchesStatus(result)
                && matchesGrade(result)
                && matchesPercentage(result)
                && matchesSubjectAndMarks(gradesForStudent);
    }

    public String labelForFileName() {
        if (isBlank(status) || ANY.equals(status)) {
            return "filtered";
        }

        return status.toLowerCase(Locale.ROOT)
                .replace(" ", "-")
                .replace("_", "-");
    }

    private boolean matchesSearch(StudentResult result) {
        if (isBlank(searchText)) {
            return true;
        }

        String q = searchText.trim().toLowerCase(Locale.ROOT);
        String id = result.student().getStudentId() == null
                ? ""
                : result.student().getStudentId().toLowerCase(Locale.ROOT);
        String name = result.student().getStudentName() == null
                ? ""
                : result.student().getStudentName().toLowerCase(Locale.ROOT);

        return id.contains(q) || name.contains(q);
    }

    private boolean matchesStatus(StudentResult result) {
        if (isBlank(status) || ANY.equals(status)) {
            return true;
        }

        if (NO_MARKS.equals(status)) {
            return !result.hasMarks();
        }

        return status.equalsIgnoreCase(result.status());
    }

    private boolean matchesGrade(StudentResult result) {
        if (grades == null || grades.isEmpty()) {
            return true;
        }

        return grades.contains(result.grade());
    }

    private boolean matchesPercentage(StudentResult result) {
        if (percentageMin == null && percentageMax == null) {
            return true;
        }

        if (!result.hasMarks()) {
            return false;
        }

        boolean okMin = percentageMin == null || result.percentage() >= percentageMin;
        boolean okMax = percentageMax == null || result.percentage() <= percentageMax;
        return okMin && okMax;
    }

    private boolean matchesSubjectAndMarks(List<Grade> gradesForStudent) {
        if (isBlank(subject)) {
            return true;
        }

        List<Grade> subjectGrades = gradesForStudent == null
                ? List.of()
                : gradesForStudent.stream()
                        .filter(g -> g.getSubjectName() != null
                                && g.getSubjectName().equalsIgnoreCase(subject.trim()))
                        .toList();

        if (subjectGrades.isEmpty()) {
            return false;
        }

        if (isBlank(marksCondition) || MARK_ANY.equals(marksCondition)) {
            return true;
        }

        return subjectGrades.stream()
                .anyMatch(g -> matchesMark(g.getMarks()));
    }

    private boolean matchesMark(double marks) {
        if (MARK_GTE.equals(marksCondition)) {
            return markValue == null || marks >= markValue;
        }

        if (MARK_LTE.equals(marksCondition)) {
            return markValue == null || marks <= markValue;
        }

        if (MARK_EQ.equals(marksCondition)) {
            return markValue == null || Math.abs(marks - markValue) < 0.0001;
        }

        if (MARK_BETWEEN.equals(marksCondition)) {
            boolean okMin = markMin == null || marks >= markMin;
            boolean okMax = markMax == null || marks <= markMax;
            return okMin && okMax;
        }

        return true;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
