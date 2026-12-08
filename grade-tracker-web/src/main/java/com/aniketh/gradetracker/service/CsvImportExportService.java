package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.repository.GradeRepository;
import com.aniketh.gradetracker.repository.StudentRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * CSV export and CSV + Excel import with preview, for the LOGGED-IN user only.
 *
 * Imported students always belong to the current account, so two users can both
 * import a student with ID "CS101" without touching each other's records.
 *
 * Duplicate handling:
 *   - subject already in the database  -> row is marked "will update"
 *   - same ID + subject twice in one file -> second row is an error
 *   - same ID with a different name in one file -> error, because it is ambiguous
 */
@Service
@Transactional
public class CsvImportExportService {

    private static final Logger log = LoggerFactory.getLogger(CsvImportExportService.class);

    public static final int MAX_ROWS = 5000;
    public static final int MAX_SUBJECT_COLUMNS = 100;
    public static final long MAX_BYTES = 5 * 1024 * 1024; // 5 MB

    private static final List<String> LONG_HEADERS =
            List.of("student_id", "student_name", "subject", "marks");

    private final StudentRepository studentRepository;
    private final GradeRepository gradeRepository;
    private final CurrentUserService currentUserService;
    private final SubjectService subjectService;

    public CsvImportExportService(
            StudentRepository studentRepository,
            GradeRepository gradeRepository,
            CurrentUserService currentUserService,
            SubjectService subjectService) {
        this.studentRepository = studentRepository;
        this.gradeRepository = gradeRepository;
        this.currentUserService = currentUserService;
        this.subjectService = subjectService;
    }

    private record SubjectColumn(String name, int index) {}

    // =========================================================
    // PUBLIC RECORDS
    // =========================================================

    /** One row in the preview table shown to the user before saving. */
    public record PreviewRow(
            int rowNumber,
            String studentId,
            String studentName,
            String subject,
            String rawMarks,
            boolean valid,
            String error,
            boolean isDuplicate   // mark already exists, will UPDATE not insert
    ) {}

    /** Summary returned after a successful save. */
    public record ImportSummary(
            int rowsProcessed,
            int studentsCreated,
            int existingStudentsReused,
            int gradesCreated,
            int gradesUpdated,
            int subjectsAdded
    ) {}

    /** Everything one preview run needs: database state plus what the file already used. */
    private record ImportContext(
            Map<String, Student> existingStudents,
            Map<String, Map<String, Grade>> existingGrades,
            Map<String, String> namesSeenInFile,
            Map<String, Integer> subjectsSeenInFile
    ) {
        static ImportContext create(
                Map<String, Student> students,
                Map<String, Map<String, Grade>> grades) {
            return new ImportContext(students, grades, new HashMap<>(), new HashMap<>());
        }
    }

    // =========================================================
    // TEMPLATE
    // =========================================================

    public byte[] sampleCsvTemplate() {
        return withBom("student_id,student_name,subject,marks\r\n"
                + "CS101,Ravi Kumar,Mathematics,85\r\n"
                + "CS101,Ravi Kumar,Science,78\r\n"
                + "CS102,Priya Sharma,Mathematics,92\r\n");
    }

    // =========================================================
    // PREVIEW  (parse + validate, do NOT save)
    // =========================================================

    @Transactional(readOnly = true)
    public List<PreviewRow> preview(byte[] fileBytes, String fileName) {
        if (fileBytes == null || fileBytes.length == 0) {
            throw new IllegalArgumentException("Please upload a non-empty file.");
        }
        if (fileBytes.length > MAX_BYTES) {
            throw new IllegalArgumentException(
                    "File is too large. Maximum size is 5 MB.");
        }
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".xlsx")) {
            return previewExcel(fileBytes);
        }
        return previewCsv(fileBytes);
    }

    // =========================================================
    // SAVE  (call only after preview is shown and user confirms)
    // =========================================================

    public ImportSummary save(List<PreviewRow> rows) {
        List<PreviewRow> valid = rows.stream()
                .filter(PreviewRow::valid)
                .toList();

        if (valid.isEmpty()) {
            throw new IllegalArgumentException("No valid rows to save.");
        }

        AppUser owner = currentUser();
        Map<String, Student> existingStudents = loadExistingStudents();
        Map<String, Map<String, Grade>> existingGrades = loadExistingGrades();

        // Group valid rows by student so each student is created only once
        Map<String, List<PreviewRow>> byStudent = new LinkedHashMap<>();
        for (PreviewRow row : valid) {
            byStudent.computeIfAbsent(
                    normalizeId(row.studentId()),
                    ignored -> new ArrayList<>()).add(row);
        }

        int studentsCreated = 0;
        int existingStudentsReused = 0;
        int gradesCreated = 0;
        int gradesUpdated = 0;
        Map<String, String> importedSubjects = new LinkedHashMap<>();

        for (Map.Entry<String, List<PreviewRow>> entry : byStudent.entrySet()) {
            String key = entry.getKey();
            List<PreviewRow> studentRows = entry.getValue();
            PreviewRow first = studentRows.get(0);

            Student student = existingStudents.get(key);
            if (student == null) {
                student = studentRepository.save(
                        new Student(owner, first.studentId(), first.studentName()));
                existingStudents.put(key, student);
                studentsCreated++;
            } else {
                existingStudentsReused++;
            }

            Map<String, Grade> studentGrades =
                    existingGrades.computeIfAbsent(key, ignored -> new HashMap<>());

            for (PreviewRow row : studentRows) {
                if (row.subject() == null || row.subject().isBlank()) {
                    continue; // student-only row
                }
                String subjectKey = normalizeSubject(row.subject());
                importedSubjects.putIfAbsent(subjectKey, cleanSubject(row.subject()));
                double mark = Double.parseDouble(row.rawMarks());

                Grade existing = studentGrades.get(subjectKey);
                if (existing != null) {
                    existing.setMarks(mark);
                    gradeRepository.save(existing);
                    gradesUpdated++;
                } else {
                    Grade newGrade = new Grade(student, row.subject(), mark);
                    gradeRepository.save(newGrade);
                    studentGrades.put(subjectKey, newGrade);
                    gradesCreated++;
                }
            }
        }

        int subjectsAdded = 0;
        if (!importedSubjects.isEmpty()) {
            Set<String> knownSubjects = new HashSet<>();
            try {
                for (String existing : subjectService.subjectNamesForCurrentUser()) {
                    knownSubjects.add(normalizeSubject(existing));
                }
            } catch (RuntimeException ex) {
                log.warn("Could not load existing subjects during import: {}", ex.getMessage());
            }

            for (Map.Entry<String, String> subjectEntry : importedSubjects.entrySet()) {
                try {
                    boolean isNew = !knownSubjects.contains(subjectEntry.getKey());
                    subjectService.addIfMissing(subjectEntry.getValue());
                    if (isNew) {
                        knownSubjects.add(subjectEntry.getKey());
                        subjectsAdded++;
                    }
                } catch (RuntimeException ex) {
                    log.warn("Could not add imported subject '{}' to user list: {}",
                            subjectEntry.getValue(), ex.getMessage());
                }
            }
        }

        return new ImportSummary(
                valid.size(),
                studentsCreated,
                existingStudentsReused,
                gradesCreated,
                gradesUpdated,
                subjectsAdded);
    }

    // =========================================================
    // CSV PREVIEW
    // =========================================================

    private List<PreviewRow> previewCsv(byte[] fileBytes) {
        String content = new String(fileBytes, StandardCharsets.UTF_8);
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }

        List<List<String>> records = parseCsv(content);
        if (records.isEmpty()) {
            throw new IllegalArgumentException("CSV file is empty.");
        }

        List<String> header = records.get(0);
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < header.size(); i++) {
            columns.put(canonicalHeader(header.get(i)), i);
        }

        boolean isLong = columns.containsKey("student_id")
                && columns.containsKey("subject")
                && columns.containsKey("marks");

        if (isLong) {
            return previewLongCsvRecords(records, columns);
        }
        return previewMatrixCsvRecords(records, columns);
    }

    private List<PreviewRow> previewLongCsvRecords(
            List<List<String>> records, Map<String, Integer> columns) {

        for (String required : LONG_HEADERS) {
            if (!columns.containsKey(required)) {
                throw new IllegalArgumentException(
                        "Missing required column: " + required);
            }
        }

        ImportContext context = newContext();
        List<PreviewRow> preview = new ArrayList<>();
        int dataRows = 0;

        for (int i = 1; i < records.size(); i++) {
            List<String> row = records.get(i);
            if (isEmptyRow(row)) continue;
            if (++dataRows > MAX_ROWS) {
                throw new IllegalArgumentException(
                        "File has more than " + MAX_ROWS + " rows. Split it into smaller files.");
            }
            String studentId = getValue(row, columns.get("student_id"));
            String studentName = cleanName(getValue(row, columns.getOrDefault("student_name", -1)));
            String subject = cleanSubject(getValue(row, columns.getOrDefault("subject", -1)));
            String rawMarks = getValue(row, columns.getOrDefault("marks", -1));
            preview.add(buildPreviewRow(i + 1, studentId, studentName,
                    subject, rawMarks, context));
        }

        if (preview.isEmpty()) {
            throw new IllegalArgumentException("CSV has no data rows.");
        }
        return preview;
    }

    private List<PreviewRow> previewMatrixCsvRecords(
            List<List<String>> records, Map<String, Integer> columns) {

        if (records.size() < 2) {
            throw new IllegalArgumentException(
                    "Could not detect CSV format. Use long format: student_id, student_name, subject, marks.");
        }

        List<String> header = records.get(0);
        if (header.size() < 3) {
            throw new IllegalArgumentException(
                    "Matrix CSV must have at least 3 columns: ID, Name, one subject.");
        }

        int idCol = columns.getOrDefault("student_id", 0);
        int nameCol = columns.getOrDefault("student_name", 1);

        List<SubjectColumn> subjects = new ArrayList<>();
        for (int i = 0; i < header.size(); i++) {
            if (i == idCol || i == nameCol) continue;
            String sub = header.get(i).trim();
            if (!sub.isBlank() && !isNonSubjectColumn(sub)) {
                subjects.add(new SubjectColumn(sub, i));
            }
        }

        if (subjects.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not detect CSV format. Use long format: student_id, student_name, subject, marks.");
        }
        if (subjects.size() > MAX_SUBJECT_COLUMNS) {
            throw new IllegalArgumentException(
                    "Too many columns (" + subjects.size() + "). Maximum is 100 subject columns per file.");
        }

        ImportContext context = newContext();
        List<PreviewRow> preview = new ArrayList<>();
        int dataRows = 0;

        for (int i = 1; i < records.size(); i++) {
            List<String> row = records.get(i);
            if (isEmptyRow(row)) continue;
            if (++dataRows > MAX_ROWS) {
                throw new IllegalArgumentException(
                        "File has more than " + MAX_ROWS + " rows.");
            }
            String studentId = getValue(row, idCol);
            String studentName = cleanName(getValue(row, nameCol));

            for (SubjectColumn subject : subjects) {
                String raw = getValue(row, subject.index());
                if (raw.isBlank()) continue;
                preview.add(buildPreviewRow(i + 1, studentId, studentName,
                        subject.name(), raw, context));
            }
        }

        if (preview.isEmpty()) {
            throw new IllegalArgumentException("No data found in matrix CSV.");
        }
        return preview;
    }

    // =========================================================
    // EXCEL PREVIEW
    // =========================================================

    private List<PreviewRow> previewExcel(byte[] fileBytes) {
        try (Workbook wb = new XSSFWorkbook(
                new ByteArrayInputStream(fileBytes))) {

            Sheet sheet = pickImportSheet(wb);
            if (sheet == null) {
                throw new IllegalArgumentException("Excel file has no sheets.");
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new IllegalArgumentException("Excel sheet is empty.");
            }

            Map<String, Integer> columns = new HashMap<>();
            for (int c = 0; c <= headerRow.getLastCellNum(); c++) {
                Cell cell = headerRow.getCell(c);
                if (cell != null) {
                    String val = canonicalHeader(cellString(cell));
                    if (!val.isBlank()) columns.put(val, c);
                }
            }

            boolean isLong = columns.containsKey("student_id")
                    && columns.containsKey("subject")
                    && columns.containsKey("marks");

            if (isLong) {
                return previewLongExcel(sheet, columns);
            }
            return previewMatrixExcel(sheet, columns, headerRow);

        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "The file could not be read as an Excel workbook. Make sure it is a real .xlsx file.",
                    ex);
        }
    }

    // The exported workbook has 3 sheets: Results (summary, not importable),
    // Marks (one row per mark) and Matrix (students x subjects). Choose a usable one.
    private Sheet pickImportSheet(Workbook wb) {
        Sheet marks = wb.getSheet("Marks");
        if (marks != null) return marks;
        Sheet matrix = wb.getSheet("Matrix");
        if (matrix != null) return matrix;
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            String name = wb.getSheetName(i);
            if (name != null && !name.equalsIgnoreCase("Results")) {
                return wb.getSheetAt(i);
            }
        }
        return wb.getNumberOfSheets() > 0 ? wb.getSheetAt(0) : null;
    }

    private List<PreviewRow> previewLongExcel(
            Sheet sheet, Map<String, Integer> columns) {

        ImportContext context = newContext();
        List<PreviewRow> preview = new ArrayList<>();
        int dataRows = 0;

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;
            if (isEmptyExcelRow(row)) continue;
            if (++dataRows > MAX_ROWS) {
                throw new IllegalArgumentException(
                        "File has more than " + MAX_ROWS + " rows.");
            }

            String studentId = excelCell(row, columns.get("student_id"));
            String studentName = cleanName(
                    excelCell(row, columns.getOrDefault("student_name", -1)));
            String subject = cleanSubject(
                    excelCell(row, columns.getOrDefault("subject", -1)));
            String rawMarks = excelCell(row, columns.getOrDefault("marks", -1));

            preview.add(buildPreviewRow(i + 1, studentId, studentName,
                    subject, rawMarks, context));
        }

        if (preview.isEmpty()) {
            throw new IllegalArgumentException("Excel sheet has no data rows.");
        }
        return preview;
    }

    private List<PreviewRow> previewMatrixExcel(
            Sheet sheet, Map<String, Integer> columns, Row headerRow) {

        int idCol = columns.getOrDefault("student_id", 0);
        int nameCol = columns.getOrDefault("student_name", 1);

        List<SubjectColumn> subjects = new ArrayList<>();
        for (int c = 0; c <= headerRow.getLastCellNum(); c++) {
            if (c == idCol || c == nameCol) continue;
            Cell cell = headerRow.getCell(c);
            if (cell != null) {
                String sub = cellString(cell).trim();
                if (!sub.isBlank() && !isNonSubjectColumn(sub)) {
                    subjects.add(new SubjectColumn(sub, c));
                }
            }
        }

        if (subjects.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not detect Excel format. Use long format or matrix format with subject columns.");
        }
        if (subjects.size() > MAX_SUBJECT_COLUMNS) {
            throw new IllegalArgumentException(
                    "Too many columns (" + subjects.size() + "). Maximum is 100 subject columns per file.");
        }

        ImportContext context = newContext();
        List<PreviewRow> preview = new ArrayList<>();
        int dataRows = 0;

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || isEmptyExcelRow(row)) continue;
            if (++dataRows > MAX_ROWS) {
                throw new IllegalArgumentException(
                        "File has more than " + MAX_ROWS + " rows.");
            }

            String studentId = excelCell(row, idCol);
            String studentName = cleanName(excelCell(row, nameCol));

            for (SubjectColumn subject : subjects) {
                String raw = excelCell(row, subject.index());
                if (raw.isBlank()) continue;
                preview.add(buildPreviewRow(i + 1, studentId, studentName,
                        subject.name(), raw, context));
            }
        }

        if (preview.isEmpty()) {
            throw new IllegalArgumentException("No data found in Excel sheet.");
        }
        return preview;
    }

    // =========================================================
    // SHARED PREVIEW ROW BUILDER
    // =========================================================

    private PreviewRow buildPreviewRow(
            int rowNumber,
            String studentId,
            String studentName,
            String subject,
            String rawMarks,
            ImportContext context) {

        try {
            InputValidator.validateStudentId(studentId);
            InputValidator.validateName(studentName);

            String studentKey = normalizeId(studentId);

            // Same ID used twice in this file with a different name is ambiguous
            String nameSeen = context.namesSeenInFile().get(studentKey);
            if (nameSeen == null) {
                context.namesSeenInFile().put(studentKey, studentName);
            } else if (!nameSeen.equalsIgnoreCase(studentName)) {
                throw new IllegalArgumentException(
                        "Same student ID with a different name. Earlier rows use \""
                                + nameSeen + "\".");
            }

            boolean subjectBlank = subject == null || subject.isBlank();
            boolean marksBlank = rawMarks == null || rawMarks.isBlank();

            if (subjectBlank && marksBlank) {
                // Student-only row is valid
                return new PreviewRow(rowNumber, studentId, studentName,
                        "", "", true, "", false);
            }

            if (subjectBlank || marksBlank) {
                throw new IllegalArgumentException(
                        "Both subject and marks are required.");
            }

            InputValidator.validateSubjectName(subject);
            double mark = InputValidator.parseMark(rawMarks, subject);

            String subjectKey = normalizeSubject(subject);
            String pairKey = studentKey + "|" + subjectKey;

            // Same student + same subject twice in one file: keep only the first one
            Integer firstRow = context.subjectsSeenInFile().get(pairKey);
            if (firstRow != null) {
                throw new IllegalArgumentException(
                        "Duplicate in file: this subject is already given for this student in row "
                                + firstRow + ".");
            }
            context.subjectsSeenInFile().put(pairKey, rowNumber);

            boolean isDuplicate = context.existingGrades()
                    .getOrDefault(studentKey, Map.of())
                    .containsKey(subjectKey);

            return new PreviewRow(rowNumber, studentId, studentName,
                    subject, String.valueOf(mark), true, "", isDuplicate);

        } catch (IllegalArgumentException ex) {
            return new PreviewRow(rowNumber, studentId, studentName,
                    subject, rawMarks, false, ex.getMessage(), false);
        }
    }

    // =========================================================
    // DB LOADERS  (current user only)
    // =========================================================

    private ImportContext newContext() {
        return ImportContext.create(loadExistingStudents(), loadExistingGrades());
    }

    @Transactional(readOnly = true)
    public Map<String, Student> loadExistingStudents() {
        Map<String, Student> map = new HashMap<>();
        for (Student s : studentRepository.findAllByOwnerOrderByStudentIdAsc(currentUser())) {
            map.put(normalizeId(s.getStudentId()), s);
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Map<String, Map<String, Grade>> loadExistingGrades() {
        Map<String, Map<String, Grade>> map = new HashMap<>();
        for (Grade g : gradeRepository.findAllByStudent_Owner(currentUser())) {
            map.computeIfAbsent(
                            normalizeId(g.getStudent().getStudentId()),
                            ignored -> new HashMap<>())
                    .put(normalizeSubject(g.getSubjectName()), g);
        }
        return map;
    }

    private AppUser currentUser() {
        return currentUserService.getCurrentUser();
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
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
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
                    insideQuotes = true;
                } else if (ch == ',') {
                    currentRow.add(field.toString());
                    field.setLength(0);
                } else if (ch == '\n' || ch == '\r') {
                    currentRow.add(field.toString());
                    field.setLength(0);
                    rows.add(currentRow);
                    currentRow = new ArrayList<>();
                    if (ch == '\r' && i + 1 < content.length()
                            && content.charAt(i + 1) == '\n') {
                        i++;
                    }
                } else {
                    field.append(ch);
                }
            }
        }
        if (!insideQuotes && (field.length() > 0 || !currentRow.isEmpty())) {
            currentRow.add(field.toString());
            rows.add(currentRow);
        }
        return rows;
    }

    // =========================================================
    // EXCEL HELPERS
    // =========================================================

    private static String cellString(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? ""
                    : formatNumeric(cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> {
                try {
                    yield formatNumeric(cell.getNumericCellValue());
                } catch (Exception e) {
                    yield cell.getStringCellValue();
                }
            }
            default -> "";
        };
    }

    private static String formatNumeric(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private static String excelCell(Row row, int col) {
        if (col < 0 || row == null) return "";
        return cellString(row.getCell(col)).trim();
    }

    private static boolean isEmptyExcelRow(Row row) {
        for (int c = row.getFirstCellNum(); c <= row.getLastCellNum(); c++) {
            if (!cellString(row.getCell(c)).isBlank()) return false;
        }
        return true;
    }

    // =========================================================
    // HELPERS
    // =========================================================

    // Accepts "Student ID", "student id", "student_id", "Name", "Score" etc.
    private static String canonicalHeader(String raw) {
        String trimmed = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        String key = trimmed.replaceAll("[^a-z0-9]", "");
        return switch (key) {
            case "studentid", "id", "rollno", "rollnumber" -> "student_id";
            case "studentname", "name" -> "student_name";
            case "subject", "subjectname" -> "subject";
            case "marks", "mark", "score", "marksobtained" -> "marks";
            default -> trimmed;
        };
    }

    // Summary columns from our own export are not subjects
    private static boolean isNonSubjectColumn(String header) {
        String key = header.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return List.of("percentage", "total", "average", "rank", "grade",
                "status", "subjects", "subject", "marks", "mark").contains(key);
    }

    private static String getValue(List<String> row, int index) {
        if (index < 0 || index >= row.size()) return "";
        return row.get(index).trim();
    }

    private static boolean isEmptyRow(List<String> row) {
        return row.stream().allMatch(v -> v == null || v.isBlank());
    }

    private static String cleanName(String name) {
        return name == null ? null : name.trim().replaceAll("\\s+", " ");
    }

    private static String cleanSubject(String subject) {
        return subject == null ? "" : subject.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeId(String id) {
        return id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeSubject(String subject) {
        return subject == null ? ""
                : subject.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static byte[] withBom(String content) {
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[body.length + 3];
        out[0] = (byte) 0xEF;
        out[1] = (byte) 0xBB;
        out[2] = (byte) 0xBF;
        System.arraycopy(body, 0, out, 3, body.length);
        return out;
    }
}
