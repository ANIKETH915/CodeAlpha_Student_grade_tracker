package service;

import model.Student;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business logic for in-memory student management, filtering, ranking,
 * statistics, and CSV persistence.
 */
public class GradeTrackerService {

    public static final String[] GRADE_ORDER = {"A+", "A", "B+", "B", "C", "D", "F"};
    public static final String DEFAULT_DATA_FILE = "students_data.csv";
    public static final String BACKUP_DATA_FILE = "students_backup.csv";

    private final ArrayList<Student> students = new ArrayList<>();

    public List<Student> getAllStudents() {
        return new ArrayList<>(students);
    }

    public int getStudentCount() {
        return students.size();
    }

    public boolean isEmpty() {
        return students.isEmpty();
    }

    public boolean existsById(String studentId) {
        return findById(studentId) != null;
    }

    public Student findById(String studentId) {
        if (studentId == null) {
            return null;
        }
        for (Student student : students) {
            if (student.getStudentId().equalsIgnoreCase(studentId.trim())) {
                return student;
            }
        }
        return null;
    }

    public void addStudent(Student student) {
        if (existsById(student.getStudentId())) {
            throw new IllegalArgumentException(
                "Student ID \"" + student.getStudentId() + "\" already exists.");
        }
        students.add(student);
    }

    public void updateStudent(String originalId, Student updated) {
        Student existing = findById(originalId);
        if (existing == null) {
            throw new IllegalArgumentException("Student not found: " + originalId);
        }
        if (!originalId.equalsIgnoreCase(updated.getStudentId())
                && existsById(updated.getStudentId())) {
            throw new IllegalArgumentException(
                "Student ID \"" + updated.getStudentId() + "\" already exists.");
        }
        existing.setStudentId(updated.getStudentId());
        existing.setName(updated.getName());
        existing.setMarks(updated.getMarks());
    }

    public void deleteStudent(String studentId) {
        Student existing = findById(studentId);
        if (existing == null) {
            throw new IllegalArgumentException("Student not found: " + studentId);
        }
        students.remove(existing);
    }

    public void clearAll() {
        students.clear();
    }

    /**
     * Combined search + grade + pass/fail filter (does not mutate the master list).
     */
    public List<Student> filter(String query, String gradeFilter, String statusFilter) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        ArrayList<Student> results = new ArrayList<>();
        for (Student student : students) {
            boolean matchesQuery = q.isEmpty()
                || student.getStudentId().toLowerCase(Locale.ROOT).contains(q)
                || student.getName().toLowerCase(Locale.ROOT).contains(q);
            boolean matchesGrade = gradeFilter == null
                || gradeFilter.equals("All Grades")
                || student.getGrade().equals(gradeFilter);
            boolean matchesStatus = statusFilter == null
                || statusFilter.equals("All Status")
                || student.getStatus().equalsIgnoreCase(statusFilter);
            if (matchesQuery && matchesGrade && matchesStatus) {
                results.add(student);
            }
        }
        return results;
    }

    public void sortBy(String option) {
        switch (option) {
            case "Percentage" -> students.sort(
                Comparator.comparingDouble(Student::getPercentage).reversed());
            case "Average" -> students.sort(
                Comparator.comparingDouble(Student::getAverage).reversed());
            case "Highest Marks" -> students.sort(
                Comparator.comparingDouble(Student::getHighest).reversed());
            case "Lowest Marks" -> students.sort(
                Comparator.comparingDouble(Student::getLowest));
            default -> students.sort(
                Comparator.comparing(s -> s.getName().toLowerCase(Locale.ROOT)));
        }
    }

    /** Rank by percentage (1 = highest). Ties share the better rank. */
    public int getRank(Student target) {
        if (target == null || students.isEmpty()) {
            return 0;
        }
        int rank = 1;
        double targetPct = target.getPercentage();
        for (Student student : students) {
            if (student.getPercentage() > targetPct) {
                rank++;
            }
        }
        return rank;
    }

    public List<Student> getTopPerformers(int count) {
        ArrayList<Student> sorted = new ArrayList<>(students);
        sorted.sort(Comparator.comparingDouble(Student::getPercentage).reversed());
        return sorted.subList(0, Math.min(count, sorted.size()));
    }

    public List<Student> getBottomPerformers(int count) {
        ArrayList<Student> sorted = new ArrayList<>(students);
        sorted.sort(Comparator.comparingDouble(Student::getPercentage));
        return sorted.subList(0, Math.min(count, sorted.size()));
    }

    public Map<String, Integer> getGradeDistribution() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String grade : GRADE_ORDER) {
            map.put(grade, 0);
        }
        for (Student student : students) {
            map.merge(student.getGrade(), 1, Integer::sum);
        }
        return map;
    }

    public double getClassAverage() {
        if (students.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (Student student : students) {
            sum += student.getPercentage();
        }
        return sum / students.size();
    }

    public double getPassRate() {
        if (students.isEmpty()) {
            return 0.0;
        }
        int pass = 0;
        for (Student student : students) {
            if ("Pass".equals(student.getStatus())) {
                pass++;
            }
        }
        return (pass * 100.0) / students.size();
    }

    public Student getHighestScorer() {
        if (students.isEmpty()) {
            return null;
        }
        Student top = students.get(0);
        for (Student student : students) {
            if (student.getPercentage() > top.getPercentage()) {
                top = student;
            }
        }
        return top;
    }

    public Student getLowestScorer() {
        if (students.isEmpty()) {
            return null;
        }
        Student low = students.get(0);
        for (Student student : students) {
            if (student.getPercentage() < low.getPercentage()) {
                low = student;
            }
        }
        return low;
    }

    public String buildPerformanceSummary() {
        if (students.isEmpty()) {
            return "No student data available yet.";
        }
        Map<String, Integer> dist = getGradeDistribution();
        int aPlus = dist.getOrDefault("A+", 0) + dist.getOrDefault("A", 0);
        return String.format(
            "Class avg %.1f%%  |  Pass rate %.0f%%  |  A/A+ : %d  |  Failures : %d",
            getClassAverage(),
            getPassRate(),
            aPlus,
            dist.getOrDefault("F", 0)
        );
    }

    // -------------------------------------------------------------------------
    // Persistence (CSV)
    // -------------------------------------------------------------------------

    public void saveToCsv(Path path) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write("studentId,name,mathematics,science,english,history,computer");
            writer.newLine();
            for (Student s : students) {
                writer.write(escape(s.getStudentId()));
                writer.write(',');
                writer.write(escape(s.getName()));
                for (int i = 0; i < Student.SUBJECTS.length; i++) {
                    writer.write(',');
                    writer.write(Double.toString(s.getMark(i)));
                }
                writer.newLine();
            }
        }
    }

    public int loadFromCsv(Path path, boolean replaceExisting) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path);
        }
        ArrayList<Student> loaded = new ArrayList<>();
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
                loaded.add(parseCsvLine(line));
            }
        }
        if (replaceExisting) {
            students.clear();
            students.addAll(loaded);
            return loaded.size();
        }
        int added = 0;
        for (Student student : loaded) {
            if (!existsById(student.getStudentId())) {
                students.add(student);
                added++;
            }
        }
        return added;
    }

    public void backupTo(Path backupPath) throws IOException {
        Path temp = backupPath.resolveSibling(backupPath.getFileName() + ".tmp");
        saveToCsv(temp);
        Files.move(temp, backupPath, StandardCopyOption.REPLACE_EXISTING);
    }

    public String buildReportCard(Student s) {
        StringBuilder sb = new StringBuilder();
        sb.append("==================================================\n");
        sb.append("           STUDENT REPORT CARD\n");
        sb.append("     CodeAlpha Student Grade Tracker\n");
        sb.append("==================================================\n\n");
        sb.append(String.format("Student ID   : %s%n", s.getStudentId()));
        sb.append(String.format("Name         : %s%n", s.getName()));
        sb.append(String.format("Class Rank   : %d / %d%n%n", getRank(s), getStudentCount()));
        sb.append("---------------- SUBJECT MARKS -----------------\n");
        for (int i = 0; i < Student.SUBJECTS.length; i++) {
            sb.append(String.format("  %-14s : %6.2f / 100%n", Student.SUBJECTS[i], s.getMark(i)));
        }
        sb.append("\n------------------ SUMMARY --------------------\n");
        sb.append(String.format("  Total        : %.2f / %.0f%n", s.getTotal(), Student.MAX_TOTAL));
        sb.append(String.format("  Average      : %.2f%n", s.getAverage()));
        sb.append(String.format("  Percentage   : %.2f%%%n", s.getPercentage()));
        sb.append(String.format("  Highest      : %.2f%n", s.getHighest()));
        sb.append(String.format("  Lowest       : %.2f%n", s.getLowest()));
        sb.append(String.format("  Grade        : %s%n", s.getGrade()));
        sb.append(String.format("  Status       : %s%n", s.getStatus()));
        sb.append("==================================================\n");
        return sb.toString();
    }

    private Student parseCsvLine(String line) {
        String[] parts = splitCsv(line);
        if (parts.length < 7) {
            throw new IllegalArgumentException("Invalid CSV row: " + line);
        }
        String id = parts[0].trim();
        String name = parts[1].trim();
        double[] marks = new double[Student.SUBJECTS.length];
        for (int i = 0; i < Student.SUBJECTS.length; i++) {
            marks[i] = Double.parseDouble(parts[i + 2].trim());
            if (marks[i] < 0 || marks[i] > 100) {
                throw new IllegalArgumentException("Marks out of range for ID " + id);
            }
        }
        if (id.isEmpty() || name.isEmpty()) {
            throw new IllegalArgumentException("ID and Name are required in CSV.");
        }
        return new Student(id, name, marks);
    }

    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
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
}
