package service;

import dao.ResultDAO;
import dao.StudentDAO;
import model.Student;
import model.Subject;
import util.CsvUtil;
import util.Constants;
import util.InputValidator;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Business facade over JDBC DAOs — all operations hit MySQL.
 */
public class StudentService {

    private final StudentDAO studentDAO = new StudentDAO();
    private final ResultDAO resultDAO = new ResultDAO();
    private final SubjectService subjectService = new SubjectService();

    private String currentSort = "Name";

    public void initialize() throws SQLException {
        subjectService.initialize();
    }

    public SubjectService subjects() {
        return subjectService;
    }

    public List<Subject> getSubjects() {
        return subjectService.getSubjects();
    }

    public List<String> getSubjectNames() {
        return subjectService.getSubjectNames();
    }

    public void reloadSubjects() throws SQLException {
        subjectService.reloadCache();
    }

    public void setSortOption(String sortOption) {
        this.currentSort = sortOption == null ? "Name" : sortOption;
    }

    public String getSortOption() {
        return currentSort;
    }

    public void addStudent(String id, String name, String[] rawMarks) throws SQLException {
        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);
        double[] marks = InputValidator.parseMarks(rawMarks, getSubjectNames());
        if (studentDAO.exists(id)) {
            throw new IllegalArgumentException("Student ID \"" + id + "\" already exists.");
        }
        studentDAO.insert(new Student(id, name.trim(), marks));
    }

    public void updateStudent(String originalId, String id, String name, String[] rawMarks)
            throws SQLException {
        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);
        double[] marks = InputValidator.parseMarks(rawMarks, getSubjectNames());
        if (!originalId.equalsIgnoreCase(id) && studentDAO.exists(id)) {
            throw new IllegalArgumentException("Student ID \"" + id + "\" already exists.");
        }
        if (studentDAO.findById(originalId) == null) {
            throw new IllegalArgumentException("Student not found: " + originalId);
        }
        studentDAO.update(originalId, new Student(id, name.trim(), marks));
    }

    public void deleteStudent(String studentId) throws SQLException {
        studentDAO.delete(studentId);
    }

    public Student findById(String studentId) throws SQLException {
        return studentDAO.findById(studentId);
    }

    public List<Student> search(String query, String grade, String status) throws SQLException {
        return studentDAO.search(query, grade, status, currentSort);
    }

    public List<Student> getAllStudents() throws SQLException {
        return studentDAO.search("", "All Grades", "All Status", currentSort);
    }

    public int getStudentCount() throws SQLException {
        return studentDAO.count();
    }

    public boolean isEmpty() throws SQLException {
        return getStudentCount() == 0;
    }

    public double getClassAverage() throws SQLException {
        return resultDAO.classAverage();
    }

    public Student getHighestScorer() throws SQLException {
        return studentDAO.highestScorer();
    }

    public Student getLowestScorer() throws SQLException {
        return studentDAO.lowestScorer();
    }

    public List<Student> getTopPerformers(int n) throws SQLException {
        return studentDAO.topPerformers(n);
    }

    public List<Student> getBottomPerformers(int n) throws SQLException {
        return studentDAO.bottomPerformers(n);
    }

    public Map<String, Integer> getGradeDistribution() throws SQLException {
        return resultDAO.gradeDistribution();
    }

    public Map<String, Double> getSubjectAverages() throws SQLException {
        return studentDAO.subjectAverages();
    }

    public int getRank(String studentId) throws SQLException {
        return studentDAO.getRank(studentId);
    }

    public double getPassRate() throws SQLException {
        int total = getStudentCount();
        if (total == 0) {
            return 0.0;
        }
        List<Student> pass = studentDAO.search("", "All Grades", "Pass", "Name");
        return (pass.size() * 100.0) / total;
    }

    public String buildPerformanceSummary() throws SQLException {
        if (isEmpty()) {
            return "No student data available yet.";
        }
        Map<String, Integer> dist = getGradeDistribution();
        int aBand = dist.getOrDefault("A+", 0) + dist.getOrDefault("A", 0);
        return String.format(
            "Class avg %.1f%%  |  Pass rate %.0f%%  |  A/A+ : %d  |  F : %d",
            getClassAverage(), getPassRate(), aBand, dist.getOrDefault("F", 0));
    }

    public void exportCsv(Path path) throws SQLException, IOException {
        CsvUtil.exportStudents(getAllStudents(), getSubjectNames(), path);
    }

    public void backupCsv() throws SQLException, IOException {
        exportCsv(Path.of(Constants.BACKUP_CSV));
    }

    public void saveDefaultCsv() throws SQLException, IOException {
        exportCsv(Path.of(Constants.DEFAULT_CSV));
    }

    public static class ImportSummary {
        public int imported;
        public int skipped;
        public int invalid;
        public long timeTakenMs;
    }

    public ImportSummary importCsv(Path path, boolean skipExisting) throws SQLException, IOException {
        long startTime = System.currentTimeMillis();
        ImportSummary summary = new ImportSummary();

        List<String> subjectNames = getSubjectNames();
        if (subjectNames.isEmpty()) {
            throw new IOException("No subjects configured. Add subjects in Settings before importing.");
        }

        if (!java.nio.file.Files.exists(path)) {
            throw new java.io.FileNotFoundException("File not found: " + path);
        }

        int required = 2 + subjectNames.size();

        try (java.io.BufferedReader reader = java.nio.file.Files.newBufferedReader(path, java.nio.charset.StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header
            if (line == null) {
                throw new IOException("CSV file is empty.");
            }

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                try {
                    Student s = CsvUtil.parseLine(line, subjectNames, required);
                    if (studentDAO.exists(s.getStudentId())) {
                        if (skipExisting) {
                            summary.skipped++;
                            continue;
                        }
                        studentDAO.update(s.getStudentId(), s);
                    } else {
                        studentDAO.insert(s);
                    }
                    summary.imported++;
                } catch (Exception ex) {
                    summary.invalid++;
                    System.err.println("Skipped invalid CSV row: " + line + ". Error: " + ex.getMessage());
                }
            }
        }

        summary.timeTakenMs = System.currentTimeMillis() - startTime;
        return summary;
    }

    public void exportPdf(Student student, Path path) throws SQLException, IOException {
        int rank = getRank(student.getStudentId());
        CsvUtil.exportReportPdf(student, getSubjectNames(), rank, getStudentCount(), path);
    }

    public String buildReportCard(Student student) throws SQLException {
        return CsvUtil.buildPlainReport(
            student, getSubjectNames(), getRank(student.getStudentId()), getStudentCount());
    }
}
