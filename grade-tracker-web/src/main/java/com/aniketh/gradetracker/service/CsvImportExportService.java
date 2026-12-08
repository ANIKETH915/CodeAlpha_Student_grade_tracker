package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.repository.GradeRepository;
import com.aniketh.gradetracker.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class CsvImportExportService {

    private static final List<String> HEADERS =
            List.of("student_id", "student_name", "subject", "marks");

    private final StudentRepository studentRepository;
    private final GradeRepository gradeRepository;

    public CsvImportExportService(
            StudentRepository studentRepository,
            GradeRepository gradeRepository) {

        this.studentRepository = studentRepository;
        this.gradeRepository = gradeRepository;
    }

    public record ImportSummary(
            int rowsProcessed,
            int studentsCreated,
            int existingStudentsReused,
            int gradesCreated) {
    }

    private static class StudentPlan {

        private final String studentId;
        private final String studentName;
        private final Student existingStudent;

        private final Map<String, Double> subjectMarks =
                new LinkedHashMap<>();

        private StudentPlan(
                String studentId,
                String studentName,
                Student existingStudent) {

            this.studentId = studentId;
            this.studentName = studentName;
            this.existingStudent = existingStudent;
        }
    }

    // =========================================================
    // CSV EXPORT
    // =========================================================

    @Transactional(readOnly = true)
    public byte[] exportCsv() {

        List<Student> students =
                studentRepository.findAll(Sort.by("studentId"));

        List<Grade> grades = gradeRepository.findAll();

        Map<String, List<Grade>> gradesByStudent =
                new HashMap<>();

        for (Grade grade : grades) {
            String key = normalizeId(
                    grade.getStudent().getStudentId());

            gradesByStudent
                    .computeIfAbsent(key, ignored -> new ArrayList<>())
                    .add(grade);
        }

        StringBuilder csv = new StringBuilder();

        csv.append(String.join(",", HEADERS)).append("\r\n");

        for (Student student : students) {

            List<Grade> studentGrades = gradesByStudent.getOrDefault(
                    normalizeId(student.getStudentId()),
                    List.of()
            );

            studentGrades = new ArrayList<>(studentGrades);

            studentGrades.sort(
                    Comparator.comparing(
                            Grade::getSubjectName,
                            String.CASE_INSENSITIVE_ORDER
                    )
            );

            if (studentGrades.isEmpty()) {
                csv.append(csvValue(student.getStudentId())).append(",");
                csv.append(csvValue(student.getStudentName())).append(",");
                csv.append(",");
                csv.append("\r\n");
                continue;
            }

            for (Grade grade : studentGrades) {

                csv.append(csvValue(student.getStudentId())).append(",");
                csv.append(csvValue(student.getStudentName())).append(",");
                csv.append(csvValue(grade.getSubjectName())).append(",");
                csv.append(Double.toString(grade.getMarks()));
                csv.append("\r\n");
            }
        }

        // UTF-8 BOM helps Microsoft Excel recognize UTF-8 CSV files.
        String output = "\uFEFF" + csv;

        return output.getBytes(StandardCharsets.UTF_8);
    }

    // =========================================================
    // SAMPLE CSV TEMPLATE
    // =========================================================

    public byte[] sampleCsvTemplate() {

        String template =
                "\uFEFFstudent_id,student_name,subject,marks\r\n";

        return template.getBytes(StandardCharsets.UTF_8);
    }

    // =========================================================
    // CSV IMPORT
    // =========================================================

    public ImportSummary importCsv(byte[] fileBytes) {

        if (fileBytes == null || fileBytes.length == 0) {
            throw new IllegalArgumentException(
                    "Please upload a non-empty CSV file.");
        }

        String content = new String(
                fileBytes,
                StandardCharsets.UTF_8
        );

        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }

        List<List<String>> records = parseCsv(content);

        if (records.isEmpty()) {
            throw new IllegalArgumentException(
                    "CSV file is empty.");
        }

        List<String> header = records.get(0);

        Map<String, Integer> columns = new HashMap<>();

        for (int i = 0; i < header.size(); i++) {

            String column = header.get(i)
                    .trim()
                    .toLowerCase(Locale.ROOT);

            if (columns.putIfAbsent(column, i) != null) {
                throw new IllegalArgumentException(
                        "Duplicate CSV column: " + column);
            }
        }

        for (String required : HEADERS) {
            if (!columns.containsKey(required)) {
                throw new IllegalArgumentException(
                        "Missing required CSV column: " + required);
            }
        }

        List<String> errors = new ArrayList<>();

        Map<String, StudentPlan> plans =
                new LinkedHashMap<>();

        Map<String, Student> existingStudents =
                new HashMap<>();

        for (Student student : studentRepository.findAll()) {
            existingStudents.put(
                    normalizeId(student.getStudentId()),
                    student
            );
        }

        Map<String, Set<String>> existingSubjects =
                new HashMap<>();

        for (Grade grade : gradeRepository.findAll()) {

            String studentKey = normalizeId(
                    grade.getStudent().getStudentId());

            String subjectKey = normalizeSubject(
                    grade.getSubjectName());

            existingSubjects
                    .computeIfAbsent(studentKey, ignored -> new HashSet<>())
                    .add(subjectKey);
        }

        int rowsProcessed = 0;

        for (int rowIndex = 1;
             rowIndex < records.size();
             rowIndex++) {

            List<String> row = records.get(rowIndex);

            if (isEmptyRow(row)) {
                continue;
            }

            rowsProcessed++;

            int displayRow = rowIndex + 1;

            String studentId = getValue(
                    row, columns.get("student_id"));

            String studentName = cleanName(
                    getValue(row, columns.get("student_name")));

            String subject = cleanSubject(
                    getValue(row, columns.get("subject")));

            String rawMarks = getValue(
                    row, columns.get("marks"));

            try {

                InputValidator.validateStudentId(studentId);
                InputValidator.validateName(studentName);

                String studentKey = normalizeId(studentId);

                Student existing = existingStudents.get(studentKey);

                StudentPlan plan = plans.get(studentKey);

                if (plan == null) {

                    if (existing != null &&
                            !existing.getStudentName()
                                    .equalsIgnoreCase(studentName)) {

                        throw new IllegalArgumentException(
                                "Student ID already exists with a different name: "
                                        + existing.getStudentName());
                    }

                    plan = new StudentPlan(
                            existing != null
                                    ? existing.getStudentId()
                                    : studentId,
                            studentName,
                            existing
                    );

                    plans.put(studentKey, plan);

                } else if (!plan.studentName.equalsIgnoreCase(studentName)) {

                    throw new IllegalArgumentException(
                            "The same student ID has different names in this CSV.");
                }

                // A blank subject and blank marks means student-only row.
                if (subject.isBlank() && rawMarks.isBlank()) {
                    continue;
                }

                if (subject.isBlank() || rawMarks.isBlank()) {
                    throw new IllegalArgumentException(
                            "Both subject and marks are required.");
                }

                InputValidator.validateSubjectName(subject);

                double mark = InputValidator.parseMark(
                        rawMarks,
                        subject
                );

                String subjectKey = normalizeSubject(subject);

                Set<String> oldSubjects =
                        existingSubjects.getOrDefault(
                                studentKey,
                                Set.of()
                        );

                if (oldSubjects.contains(subjectKey)) {
                    throw new IllegalArgumentException(
                            "This student already has marks for subject: "
                                    + subject);
                }

                if (plan.subjectMarks.containsKey(subjectKey)) {
                    throw new IllegalArgumentException(
                            "Duplicate subject entry in CSV: " + subject);
                }

                plan.subjectMarks.put(subjectKey, mark);

            } catch (IllegalArgumentException ex) {

                errors.add(
                        "Row " + displayRow + ": " + ex.getMessage()
                );
            }
        }

        if (rowsProcessed == 0) {
            throw new IllegalArgumentException(
                    "CSV file does not contain any student records.");
        }

        // Do not save anything if any row is invalid.
        if (!errors.isEmpty()) {

            throw new IllegalArgumentException(
                    "CSV import failed. No records were saved:\n"
                            + String.join("\n", errors)
            );
        }

        // =====================================================
        // SAVE ONLY AFTER ALL ROWS PASS VALIDATION
        // =====================================================

        List<Student> newStudents = new ArrayList<>();

        for (StudentPlan plan : plans.values()) {

            if (plan.existingStudent == null) {
                newStudents.add(
                        new Student(
                                plan.studentId,
                                plan.studentName
                        )
                );
            }
        }

        List<Student> savedStudents =
                studentRepository.saveAll(newStudents);

        Map<String, Student> studentsToUse =
                new HashMap<>();

        for (StudentPlan plan : plans.values()) {

            if (plan.existingStudent != null) {
                studentsToUse.put(
                        normalizeId(plan.studentId),
                        plan.existingStudent
                );
            }
        }

        for (Student student : savedStudents) {
            studentsToUse.put(
                    normalizeId(student.getStudentId()),
                    student
            );
        }

        List<Grade> newGrades = new ArrayList<>();

        for (Map.Entry<String, StudentPlan> entry : plans.entrySet()) {

            StudentPlan plan = entry.getValue();

            Student student = studentsToUse.get(entry.getKey());

            for (Map.Entry<String, Double> mark :
                    plan.subjectMarks.entrySet()) {

                String subjectName = mark.getKey();

                newGrades.add(
                        new Grade(
                                student,
                                subjectName,
                                mark.getValue()
                        )
                );
            }
        }

        gradeRepository.saveAll(newGrades);

        int studentsCreated = newStudents.size();

        int existingStudentsReused =
                plans.size() - studentsCreated;

        return new ImportSummary(
                rowsProcessed,
                studentsCreated,
                existingStudentsReused,
                newGrades.size()
        );
    }

    // =========================================================
    // CSV PARSER
    // =========================================================

    private static List<List<String>> parseCsv(String content) {

        List<List<String>> rows = new ArrayList<>();

        List<String> currentRow = new ArrayList<>();

        StringBuilder field = new StringBuilder();

        boolean insideQuotes = false;

        for (int i = 0; i < content.length(); i++) {

            char ch = content.charAt(i);

            if (insideQuotes) {

                if (ch == '"') {

                    if (i + 1 < content.length()
                            && content.charAt(i + 1) == '"') {

                        field.append('"');
                        i++;

                    } else {
                        insideQuotes = false;
                    }

                } else {
                    field.append(ch);
                }

            } else {

                if (ch == '"') {

                    if (field.length() != 0) {
                        throw new IllegalArgumentException(
                                "Invalid quotation mark in CSV.");
                    }

                    insideQuotes = true;

                } else if (ch == ',') {

                    currentRow.add(field.toString());
                    field.setLength(0);

                } else if (ch == '\n' || ch == '\r') {

                    currentRow.add(field.toString());
                    field.setLength(0);

                    rows.add(currentRow);
                    currentRow = new ArrayList<>();

                    if (ch == '\r'
                            && i + 1 < content.length()
                            && content.charAt(i + 1) == '\n') {
                        i++;
                    }

                } else {
                    field.append(ch);
                }
            }
        }

        if (insideQuotes) {
            throw new IllegalArgumentException(
                    "CSV contains an unclosed quotation mark.");
        }

        if (field.length() > 0 || !currentRow.isEmpty()) {

            currentRow.add(field.toString());
            rows.add(currentRow);
        }

        return rows;
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private static String getValue(
            List<String> row,
            int index) {

        if (index < 0 || index >= row.size()) {
            return "";
        }

        return row.get(index).trim();
    }

    private static boolean isEmptyRow(List<String> row) {

        return row.stream().allMatch(
                value -> value == null || value.isBlank()
        );
    }

    private static String cleanName(String name) {

        return name == null
                ? null
                : name.trim().replaceAll("\\s+", " ");
    }

    private static String cleanSubject(String subject) {

        return subject == null
                ? ""
                : subject.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeId(String id) {

        return id.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeSubject(String subject) {

        return subject.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private static String csvValue(String value) {

        if (value == null) {
            return "";
        }

        if (value.contains(",")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r")) {

            return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        return value;
    }
}
