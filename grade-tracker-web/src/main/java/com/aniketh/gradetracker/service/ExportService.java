package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CSV and Excel export service.
 *
 * Default exports still export all of the current user's records.
 * Filtered exports can export only pass/fail/no-marks students, a grade range,
 * a percentage range, or students matching subject-mark conditions.
 */
@Service
@Transactional(readOnly = true)
public class ExportService {

    public static final String CSV_TYPE = "text/csv";
    public static final String XLSX_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final int COLUMN_WIDTH = 18 * 256;
    private static final int NAME_COLUMN_WIDTH = 28 * 256;

    private final GradeService gradeService;

    public ExportService(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    public static String stamp() {
        return LocalDate.now().toString();
    }

    // ------------------------------------------------------------------
    // Existing public methods: export everything
    // ------------------------------------------------------------------

    public byte[] resultsCsv() {
        return resultsCsv(ExportFilter.all());
    }

    public byte[] marksCsv() {
        return marksCsv(ExportFilter.all());
    }

    public byte[] workbook() {
        return workbook(ExportFilter.all());
    }

    // ------------------------------------------------------------------
    // New filtered export methods
    // ------------------------------------------------------------------

    public byte[] resultsCsv(ExportFilter filter) {
        FilteredData data = loadFilteredData(filter);

        StringBuilder csv = new StringBuilder();
        csv.append("Rank,Student ID,Name,Subjects,Total,Average,Percentage,Grade,Status\r\n");

        for (StudentResult result : data.results()) {
            Student student = result.student();

            csv.append(csvValue(rankText(result))).append(",");
            csv.append(csvValue(student.getStudentId())).append(",");
            csv.append(csvValue(student.getStudentName())).append(",");
            csv.append(result.subjectCount()).append(",");
            csv.append(formatNumber(result.total())).append(",");
            csv.append(formatNumber(result.average())).append(",");
            csv.append(formatNumber(result.percentage())).append(",");
            csv.append(csvValue(result.grade())).append(",");
            csv.append(csvValue(result.status())).append("\r\n");
        }

        return withBom(csv.toString());
    }

    public byte[] marksCsv(ExportFilter filter) {
        FilteredData data = loadFilteredData(filter);

        StringBuilder csv = new StringBuilder();
        csv.append("Student ID,Student Name,Subject,Marks\r\n");

        for (StudentResult result : data.results()) {
            Student student = result.student();
            List<Grade> marks = data.marksByStudentId()
                    .getOrDefault(normalize(student.getStudentId()), List.of());

            if (marks.isEmpty()) {
                csv.append(csvValue(student.getStudentId())).append(",");
                csv.append(csvValue(student.getStudentName())).append(",");
                csv.append(",").append("\r\n");
                continue;
            }

            for (Grade grade : marks) {
                csv.append(csvValue(student.getStudentId())).append(",");
                csv.append(csvValue(student.getStudentName())).append(",");
                csv.append(csvValue(grade.getSubjectName())).append(",");
                csv.append(formatNumber(grade.getMarks())).append("\r\n");
            }
        }

        return withBom(csv.toString());
    }

    public byte[] workbook(ExportFilter filter) {
        FilteredData data = loadFilteredData(filter);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Styles styles = createStyles(workbook);

            writeSummarySheet(workbook, styles, data, filter);
            writeResultsSheet(workbook, styles, data);
            writeMarksSheet(workbook, styles, data);
            writeMatrixSheet(workbook, styles, data);

            workbook.write(out);
            return out.toByteArray();

        } catch (IOException ex) {
            throw new IllegalStateException("Could not create Excel workbook.", ex);
        }
    }

    public int countMatching(ExportFilter filter) {
        return loadFilteredData(filter).results().size();
    }

    public List<String> subjectNames() {
        return gradeService.subjectNames();
    }

    public String fileLabel(ExportFilter filter) {
        ExportFilter safe = filter == null ? ExportFilter.all() : filter;
        return safe.labelForFileName();
    }

    // ------------------------------------------------------------------
    // Data loading and filtering
    // ------------------------------------------------------------------

    private FilteredData loadFilteredData(ExportFilter filter) {
        ExportFilter safeFilter = filter == null ? ExportFilter.all() : filter;

        List<StudentResult> allResults = gradeService.getAllResults();

        Map<String, List<Grade>> marksByStudentId = new LinkedHashMap<>();
        for (StudentResult result : allResults) {
            String studentId = result.student().getStudentId();
            List<Grade> marks = new ArrayList<>(gradeService.findByStudent(studentId));
            marks.sort(Comparator.comparing(
                    Grade::getSubjectName,
                    String.CASE_INSENSITIVE_ORDER));
            marksByStudentId.put(normalize(studentId), marks);
        }

        List<StudentResult> filtered = allResults.stream()
                .filter(result -> safeFilter.matches(
                        result,
                        marksByStudentId.getOrDefault(
                                normalize(result.student().getStudentId()),
                                List.of())))
                .toList();

        List<String> subjects = collectSubjects(filtered, marksByStudentId);

        return new FilteredData(filtered, marksByStudentId, subjects);
    }

    private List<String> collectSubjects(
            List<StudentResult> results,
            Map<String, List<Grade>> marksByStudentId) {

        Map<String, String> subjects = new LinkedHashMap<>();

        for (StudentResult result : results) {
            List<Grade> marks = marksByStudentId.getOrDefault(
                    normalize(result.student().getStudentId()),
                    List.of());

            for (Grade grade : marks) {
                String subject = grade.getSubjectName();
                if (subject != null && !subject.isBlank()) {
                    subjects.putIfAbsent(
                            subject.trim().toLowerCase(Locale.ROOT),
                            subject.trim());
                }
            }
        }

        return subjects.values().stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    private record FilteredData(
            List<StudentResult> results,
            Map<String, List<Grade>> marksByStudentId,
            List<String> subjects
    ) {
    }

    // ------------------------------------------------------------------
    // Excel sheets
    // ------------------------------------------------------------------

    private void writeSummarySheet(
            Workbook workbook,
            Styles styles,
            FilteredData data,
            ExportFilter filter) {

        Sheet sheet = workbook.createSheet("Export Summary");
        int rowIndex = 0;

        Row title = sheet.createRow(rowIndex++);
        Cell titleCell = title.createCell(0);
        titleCell.setCellValue("Student Grade Tracker - Export Summary");
        titleCell.setCellStyle(styles.title());

        rowIndex++;

        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Export date", stamp());
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Students exported",
                String.valueOf(data.results().size()));
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Status filter",
                blankToAny(filter == null ? null : filter.status()));
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Search text",
                blankToAny(filter == null ? null : filter.searchText()));
        String gradesFilter = (filter == null || filter.grades() == null || filter.grades().isEmpty())
                ? "Any"
                : String.join(", ", filter.grades());
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Grades filter", gradesFilter);
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Min percentage",
                filter == null || filter.percentageMin() == null
                        ? "Any" : formatNumber(filter.percentageMin()) + "%");
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Max percentage",
                filter == null || filter.percentageMax() == null
                        ? "Any" : formatNumber(filter.percentageMax()) + "%");
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Subject filter",
                blankToAny(filter == null ? null : filter.subject()));
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Marks condition",
                blankToAny(filter == null ? null : filter.marksCondition()));
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Mark value",
                filter == null || filter.markValue() == null
                        ? "Any" : formatNumber(filter.markValue()));
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Min mark",
                filter == null || filter.markMin() == null
                        ? "Any" : formatNumber(filter.markMin()));
        rowIndex = writeKeyValue(sheet, styles, rowIndex, "Max mark",
                filter == null || filter.markMax() == null
                        ? "Any" : formatNumber(filter.markMax()));

        sheet.setColumnWidth(0, NAME_COLUMN_WIDTH);
        sheet.setColumnWidth(1, NAME_COLUMN_WIDTH);
    }

    private int writeKeyValue(
            Sheet sheet,
            Styles styles,
            int rowIndex,
            String key,
            String value) {

        Row row = sheet.createRow(rowIndex++);
        Cell keyCell = row.createCell(0);
        keyCell.setCellValue(key);
        keyCell.setCellStyle(styles.header());

        Cell valueCell = row.createCell(1);
        valueCell.setCellValue(value);
        valueCell.setCellStyle(styles.text());

        return rowIndex;
    }

    private void writeResultsSheet(
            Workbook workbook,
            Styles styles,
            FilteredData data) {

        Sheet sheet = workbook.createSheet("Results");

        String[] headers = {
                "Rank", "Student ID", "Name", "Subjects", "Total",
                "Average", "Percentage", "Grade", "Status"
        };

        writeHeader(sheet, styles, headers);

        int rowIndex = 1;
        for (StudentResult result : data.results()) {
            Student student = result.student();
            Row row = sheet.createRow(rowIndex++);

            writeText(row, 0, rankText(result), styles.text());
            writeText(row, 1, student.getStudentId(), styles.text());
            writeText(row, 2, student.getStudentName(), styles.text());
            writeNumber(row, 3, result.subjectCount(), styles.number());
            writeNumber(row, 4, result.total(), styles.number());
            writeNumber(row, 5, result.average(), styles.number());
            writeNumber(row, 6, result.percentage(), styles.number());
            writeText(row, 7, result.grade(), styles.text());
            writeText(row, 8, result.status(), styles.text());
        }

        finishSheet(sheet, headers.length);
        sheet.setColumnWidth(2, NAME_COLUMN_WIDTH);
    }

    private void writeMarksSheet(
            Workbook workbook,
            Styles styles,
            FilteredData data) {

        Sheet sheet = workbook.createSheet("Marks");

        String[] headers = {"Student ID", "Student Name", "Subject", "Marks"};
        writeHeader(sheet, styles, headers);

        int rowIndex = 1;
        for (StudentResult result : data.results()) {
            Student student = result.student();

            List<Grade> marks = data.marksByStudentId()
                    .getOrDefault(normalize(student.getStudentId()), List.of());

            if (marks.isEmpty()) {
                Row row = sheet.createRow(rowIndex++);
                writeText(row, 0, student.getStudentId(), styles.text());
                writeText(row, 1, student.getStudentName(), styles.text());
                writeText(row, 2, "", styles.text());
                writeText(row, 3, "", styles.text());
                continue;
            }

            for (Grade grade : marks) {
                Row row = sheet.createRow(rowIndex++);
                writeText(row, 0, student.getStudentId(), styles.text());
                writeText(row, 1, student.getStudentName(), styles.text());
                writeText(row, 2, grade.getSubjectName(), styles.text());
                writeNumber(row, 3, grade.getMarks(), styles.number());
            }
        }

        finishSheet(sheet, headers.length);
        sheet.setColumnWidth(1, NAME_COLUMN_WIDTH);
        sheet.setColumnWidth(2, NAME_COLUMN_WIDTH);
    }

    private void writeMatrixSheet(
            Workbook workbook,
            Styles styles,
            FilteredData data) {

        Sheet sheet = workbook.createSheet("Matrix");

        List<String> subjects = data.subjects();

        Row header = sheet.createRow(0);
        writeHeaderCell(header, 0, "Student ID", styles.header());
        writeHeaderCell(header, 1, "Name", styles.header());

        int column = 2;
        for (String subject : subjects) {
            writeHeaderCell(header, column++, subject, styles.header());
        }
        writeHeaderCell(header, column, "Percentage", styles.header());

        int rowIndex = 1;
        for (StudentResult result : data.results()) {
            Student student = result.student();
            Row row = sheet.createRow(rowIndex++);

            writeText(row, 0, student.getStudentId(), styles.text());
            writeText(row, 1, student.getStudentName(), styles.text());

            Map<String, Double> marksBySubject = new LinkedHashMap<>();
            for (Grade grade : data.marksByStudentId()
                    .getOrDefault(normalize(student.getStudentId()), List.of())) {
                marksBySubject.put(
                        grade.getSubjectName().toLowerCase(Locale.ROOT),
                        grade.getMarks());
            }

            int subjectColumn = 2;
            for (String subject : subjects) {
                Double mark = marksBySubject.get(subject.toLowerCase(Locale.ROOT));
                if (mark == null) {
                    writeText(row, subjectColumn, "", styles.text());
                } else {
                    writeNumber(row, subjectColumn, mark, styles.number());
                }
                subjectColumn++;
            }

            writeNumber(row, subjectColumn, result.percentage(), styles.number());
        }

        finishSheet(sheet, subjects.size() + 3);
        sheet.setColumnWidth(1, NAME_COLUMN_WIDTH);
    }

    // ------------------------------------------------------------------
    // Excel helpers
    // ------------------------------------------------------------------

    private void writeHeader(Sheet sheet, Styles styles, String[] headers) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            writeHeaderCell(header, i, headers[i], styles.header());
        }
    }

    private void writeHeaderCell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void writeText(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private void writeNumber(Row row, int column, double value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void finishSheet(Sheet sheet, int columnCount) {
        sheet.createFreezePane(0, 1);

        if (columnCount > 0) {
            sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, columnCount - 1));
        }

        for (int i = 0; i < columnCount; i++) {
            sheet.setColumnWidth(i, COLUMN_WIDTH);
        }
    }

    private Styles createStyles(Workbook workbook) {
        Font headerFont = workbook.createFont();
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        headerFont.setBold(true);

        CellStyle header = workbook.createCellStyle();
        header.setFont(headerFont);
        header.setFillForegroundColor(IndexedColors.INDIGO.getIndex());
        header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        header.setAlignment(HorizontalAlignment.CENTER);
        header.setBorderBottom(BorderStyle.THIN);
        header.setBorderTop(BorderStyle.THIN);
        header.setBorderLeft(BorderStyle.THIN);
        header.setBorderRight(BorderStyle.THIN);

        CellStyle text = workbook.createCellStyle();
        text.setBorderBottom(BorderStyle.THIN);
        text.setBorderTop(BorderStyle.THIN);
        text.setBorderLeft(BorderStyle.THIN);
        text.setBorderRight(BorderStyle.THIN);

        DataFormat format = workbook.createDataFormat();

        CellStyle number = workbook.createCellStyle();
        number.cloneStyleFrom(text);
        number.setDataFormat(format.getFormat("0.0"));

        Font titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 16);

        CellStyle title = workbook.createCellStyle();
        title.setFont(titleFont);

        return new Styles(header, text, number, title);
    }

    private record Styles(
            CellStyle header,
            CellStyle text,
            CellStyle number,
            CellStyle title
    ) {
    }

    // ------------------------------------------------------------------
    // CSV helpers
    // ------------------------------------------------------------------

    private static String csvValue(String value) {
        if (value == null) {
            return "";
        }

        String safe = value;

        if (safe.startsWith("=")
                || safe.startsWith("+")
                || safe.startsWith("-")
                || safe.startsWith("@")) {
            safe = "'" + safe;
        }

        if (safe.contains(",")
                || safe.contains("\"")
                || safe.contains("\n")
                || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }

        return safe;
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

    private static String formatNumber(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String rankText(StudentResult result) {
        return result.hasMarks() ? String.valueOf(result.rank()) : "-";
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToAny(String value) {
        return value == null || value.isBlank() ? "Any" : value;
    }
}
