package util;

import model.Student;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Purpose: Utility for importing and exporting student records in CSV format,
 *          as well as generating report card PDFs.
 * Responsibilities: CSV parsing, CSV generation, plain-text report compilation,
 *                   and minimal PDF structure generation.
 * Author: Academic Performance Management System
 */
public final class CsvUtil {

    private CsvUtil() {
    }

    /**
     * Exports a list of students to a CSV file.
     */
    public static void exportStudents(List<Student> students, List<String> subjectNames, Path path)
            throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write("studentId,name");
            for (String subject : subjectNames) {
                writer.write(',');
                writer.write(escape(subject.toLowerCase().replace(' ', '_')));
            }
            writer.write(",total,average,percentage,grade,status");
            writer.newLine();
            for (Student s : students) {
                writer.write(escape(s.getStudentId()));
                writer.write(',');
                writer.write(escape(s.getStudentName()));
                double[] marks = s.getMarks();
                for (int i = 0; i < subjectNames.size(); i++) {
                    writer.write(',');
                    double m = i < marks.length ? marks[i] : 0;
                    writer.write(Double.toString(m));
                }
                writer.write(',');
                writer.write(Double.toString(s.getTotal()));
                writer.write(',');
                writer.write(Double.toString(s.getAverage()));
                writer.write(',');
                writer.write(Double.toString(s.getPercentage()));
                writer.write(',');
                writer.write(escape(s.getGrade()));
                writer.write(',');
                writer.write(escape(s.getStatus()));
                writer.newLine();
            }
        }
    }

    /**
     * Imports a list of students from a CSV file.
     */
    public static List<Student> importStudents(Path path, List<String> subjectNames) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path);
        }
        if (subjectNames == null || subjectNames.isEmpty()) {
            throw new IOException("No subjects configured. Add subjects in Settings before importing.");
        }
        int required = 2 + subjectNames.size();
        List<Student> loaded = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header
            if (line == null) {
                throw new IOException("CSV file is empty.");
            }
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                loaded.add(parseLine(line, subjectNames, required));
            }
        }
        return loaded;
    }

    /**
     * Exports a student report card to a minimal PDF file.
     */
    public static void exportReportPdf(Student s, List<String> subjectNames,
                                       int rank, int totalStudents, Path path) throws IOException {
        String content = buildPlainReport(s, subjectNames, rank, totalStudents);
        byte[] pdf = MinimalPdf.ofText("Student Report Card", content);
        Files.write(path, pdf);
    }

    /**
     * Builds a plain-text representation of a student report card.
     */
    public static String buildPlainReport(Student s, List<String> subjectNames,
                                          int rank, int totalStudents) {
        StringBuilder sb = new StringBuilder();
        sb.append("STUDENT REPORT CARD\n");
        sb.append(Constants.APP_NAME).append("\n\n");
        sb.append(String.format("Student ID : %s%n", s.getStudentId()));
        sb.append(String.format("Name       : %s%n", s.getStudentName()));
        sb.append(String.format("Rank       : %d / %d%n%n", rank, totalStudents));
        sb.append("SUBJECT MARKS\n");
        double[] marks = s.getMarks();
        for (int i = 0; i < subjectNames.size(); i++) {
            double m = i < marks.length ? marks[i] : 0;
            sb.append(String.format("  %-14s : %6.2f / 100%n", subjectNames.get(i), m));
        }
        sb.append(String.format("%nTotal      : %.2f%n", s.getTotal()));
        sb.append(String.format("Average    : %.2f%n", s.getAverage()));
        sb.append(String.format("Percentage : %.2f%%%n", s.getPercentage()));
        sb.append(String.format("Highest    : %.2f%n", s.getHighest()));
        sb.append(String.format("Lowest     : %.2f%n", s.getLowest()));
        sb.append(String.format("Grade      : %s%n", s.getGrade()));
        sb.append(String.format("Status     : %s%n", s.getStatus()));
        return sb.toString();
    }

    public static Student parseLine(String line, List<String> subjectNames, int required) {
        String[] parts = splitCsv(line);
        if (parts.length < required) {
            throw new IllegalArgumentException(
                "Invalid CSV row (need id, name, " + subjectNames.size() + " marks): " + line);
        }
        String id = parts[0].trim();
        String name = parts[1].trim();
        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);
        String[] rawMarks = new String[subjectNames.size()];
        System.arraycopy(parts, 2, rawMarks, 0, subjectNames.size());
        double[] marks = InputValidator.parseMarks(rawMarks, subjectNames);
        return new Student(id, name, marks);
    }

    private static String[] splitCsv(String line) {
        ArrayList<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        tokens.add(current.toString());
        return tokens.toArray(new String[0]);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static final class MinimalPdf {
        static byte[] ofText(String title, String body) {
            StringBuilder content = new StringBuilder();
            content.append("BT /F1 11 Tf 50 780 Td 14 TL\n");
            for (String line : (title + "\n\n" + body).split("\\R", -1)) {
                content.append("(").append(escapePdf(line)).append(") '\n");
            }
            content.append("ET");
            String stream = content.toString();
            int streamLen = stream.getBytes(StandardCharsets.US_ASCII).length;

            StringBuilder pdf = new StringBuilder();
            pdf.append("%PDF-1.4\n");
            int[] offsets = new int[6];
            offsets[1] = pdf.length();
            pdf.append("1 0 obj<< /Type /Catalog /Pages 2 0 R >>endobj\n");
            offsets[2] = pdf.length();
            pdf.append("2 0 obj<< /Type /Pages /Kids [3 0 R] /Count 1 >>endobj\n");
            offsets[3] = pdf.length();
            pdf.append("3 0 obj<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] ")
                .append("/Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>endobj\n");
            offsets[4] = pdf.length();
            pdf.append("4 0 obj<< /Length ").append(streamLen).append(" >>stream\n")
                .append(stream).append("\nendstream\nendobj\n");
            offsets[5] = pdf.length();
            pdf.append("5 0 obj<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>endobj\n");
            int xref = pdf.length();
            pdf.append("xref\n0 6\n");
            pdf.append("0000000000 65535 f \n");
            for (int i = 1; i <= 5; i++) {
                pdf.append(String.format("%010d 00000 n \n", offsets[i]));
            }
            pdf.append("trailer<< /Size 6 /Root 1 0 R >>\nstartxref\n")
                .append(xref).append("\n%%EOF");
            return pdf.toString().getBytes(StandardCharsets.US_ASCII);
        }

        private static String escapePdf(String s) {
            return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
        }
    }
}
