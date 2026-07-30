package service;

import dao.ResultDAO;
import dao.StudentDAO;
import db.SqliteManager;
import model.Student;
import model.Subject;
import storage.JsonUtil;
import util.CsvUtil;
import util.Constants;
import util.InputValidator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business service layer over SQLite DAOs.
 */
public class StudentService {

    private final StudentDAO studentDAO = new StudentDAO();
    private final ResultDAO resultDAO = new ResultDAO();
    private final SubjectService subjectService = new SubjectService();

    private String currentSort = "Name";

    public void initialize() throws Exception {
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

    public void reloadSubjects() throws Exception {
        subjectService.reloadCache();
    }

    public void setSortOption(String sortOption) {
        this.currentSort = sortOption == null ? "Name" : sortOption;
    }

    public String getSortOption() {
        return currentSort;
    }

    public String getNextStudentId() throws Exception {
        String sql = "SELECT MAX(CAST(student_id AS INTEGER)) FROM students";
        try (Connection conn = SqliteManager.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                int maxId = rs.getInt(1);
                if (maxId < 1000) {
                    return "1001";
                }
                return String.valueOf(maxId + 1);
            }
        }
        return "1001";
    }

    public void addStudent(String id, String name, String[] rawMarks) throws Exception {
        if (id == null || id.trim().isEmpty()) {
            id = getNextStudentId();
        }
        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);
        double[] marks = InputValidator.parseMarks(rawMarks, getSubjectNames());
        
        if (studentDAO.exists(id)) {
            throw new IllegalArgumentException("Student ID \"" + id + "\" already exists.");
        }
        
        Student s = new Student(id, name.trim(), marks);
        s.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        studentDAO.insert(s);
    }

    public void updateStudent(String originalId, String id, String name, String[] rawMarks) throws Exception {
        if (id == null || id.trim().isEmpty()) {
            id = originalId;
        }
        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);
        double[] marks = InputValidator.parseMarks(rawMarks, getSubjectNames());
        
        if (!originalId.equalsIgnoreCase(id) && studentDAO.exists(id)) {
            throw new IllegalArgumentException("Student ID \"" + id + "\" already exists.");
        }
        if (studentDAO.findById(originalId) == null) {
            throw new IllegalArgumentException("Student not found: " + originalId);
        }

        // Auto backup before major updates (like editing a student record)
        SqliteManager.getInstance().backupDatabase();

        Student s = new Student(id, name.trim(), marks);
        studentDAO.update(originalId, s);
    }

    public void deleteStudent(String studentId) throws Exception {
        studentDAO.delete(studentId);
    }

    public Student findById(String studentId) throws Exception {
        return studentDAO.findById(studentId);
    }

    public List<Student> search(String query, String grade, String status) throws Exception {
        return studentDAO.search(query, grade, status, currentSort);
    }

    public List<Student> getAllStudents() throws Exception {
        return studentDAO.search("", "All Grades", "All Status", currentSort);
    }

    public int getStudentCount() throws Exception {
        return studentDAO.count();
    }

    public boolean isEmpty() throws Exception {
        return getStudentCount() == 0;
    }

    public double getClassAverage() throws Exception {
        return resultDAO.classAverage();
    }

    public Student getHighestScorer() throws Exception {
        return studentDAO.highestScorer();
    }

    public Student getLowestScorer() throws Exception {
        return studentDAO.lowestScorer();
    }

    public List<Student> getTopPerformers(int n) throws Exception {
        return studentDAO.topPerformers(n);
    }

    public List<Student> getBottomPerformers(int n) throws Exception {
        return studentDAO.bottomPerformers(n);
    }

    public Map<String, Integer> getGradeDistribution() throws Exception {
        return resultDAO.gradeDistribution();
    }

    public Map<String, Double> getSubjectAverages() throws Exception {
        return studentDAO.subjectAverages();
    }

    public int getRank(String studentId) throws Exception {
        return studentDAO.getRank(studentId);
    }

    public double getPassRate() throws Exception {
        int total = getStudentCount();
        if (total == 0) {
            return 0.0;
        }
        List<Student> pass = studentDAO.search("", "All Grades", "Pass", "Name");
        return (pass.size() * 100.0) / total;
    }

    public String buildPerformanceSummary() throws Exception {
        if (isEmpty()) {
            return "No student data available yet.";
        }
        Map<String, Integer> dist = getGradeDistribution();
        int aBand = dist.getOrDefault("A+", 0) + dist.getOrDefault("A", 0);
        return String.format(
            "Class avg %.1f%%  |  Pass rate %.0f%%  |  A/A+ : %d  |  F : %d",
            getClassAverage(), getPassRate(), aBand, dist.getOrDefault("F", 0));
    }

    public void resetAllData() throws Exception {
        // Auto backup before reset
        SqliteManager.getInstance().backupDatabase();
        
        try (Connection conn = SqliteManager.getInstance().getConnection();
             Statement st = conn.createStatement()) {
            st.execute("DELETE FROM student_results;");
            st.execute("DELETE FROM student_marks;");
            st.execute("DELETE FROM students;");
        }
    }

    public void exportCsv(Path path) throws Exception {
        CsvUtil.exportStudents(getAllStudents(), getSubjectNames(), path);
    }

    public void backupCsv() throws Exception {
        exportCsv(Path.of(Constants.BACKUP_CSV));
        SqliteManager.getInstance().backupDatabase();
    }

    public void saveDefaultCsv() throws Exception {
        exportCsv(Path.of(Constants.DEFAULT_CSV));
    }

    public static class ImportSummary {
        public int imported;
        public int skipped;
        public int invalid;
        public long timeTakenMs;
    }

    public ImportSummary importCsv(Path path, boolean skipExisting) throws Exception {
        // Auto backup before import
        SqliteManager.getInstance().backupDatabase();

        long startTime = System.currentTimeMillis();
        ImportSummary summary = new ImportSummary();

        List<String> subjectNames = getSubjectNames();
        if (subjectNames.isEmpty()) {
            throw new IOException("No subjects configured. Add subjects in Settings before importing.");
        }

        if (!Files.exists(path)) {
            throw new java.io.FileNotFoundException("File not found: " + path);
        }

        int required = 2 + subjectNames.size();

        try (java.io.BufferedReader reader = Files.newBufferedReader(path, java.nio.charset.StandardCharsets.UTF_8)) {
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

    public void exportJson(Path path) throws Exception {
        List<Student> list = getAllStudents();
        List<Map<String, Object>> studsList = new ArrayList<>();
        for (Student s : list) {
            Map<String, Object> studMap = new LinkedHashMap<>();
            studMap.put("studentId", s.getStudentId());
            studMap.put("studentName", s.getStudentName());
            studMap.put("createdAt", s.getCreatedAt() != null ? s.getCreatedAt().getTime() : System.currentTimeMillis());
            
            List<Double> marksList = new ArrayList<>();
            for (double m : s.getMarks()) {
                marksList.add(m);
            }
            studMap.put("marks", marksList);
            studsList.add(studMap);
        }
        String json = JsonUtil.serialize(studsList);
        Files.writeString(path, json);
    }

    @SuppressWarnings("unchecked")
    public ImportSummary importJson(Path path, boolean skipExisting) throws Exception {
        // Auto backup before import
        SqliteManager.getInstance().backupDatabase();

        long startTime = System.currentTimeMillis();
        ImportSummary summary = new ImportSummary();

        List<String> subjectNames = getSubjectNames();
        if (subjectNames.isEmpty()) {
            throw new Exception("No subjects configured. Add subjects in Settings before importing.");
        }

        if (!Files.exists(path)) {
            throw new java.io.FileNotFoundException("File not found: " + path);
        }

        String content = Files.readString(path);
        Object parsedObj = JsonUtil.parse(content);
        if (!(parsedObj instanceof List)) {
            throw new Exception("Invalid JSON import file. Root must be a list.");
        }

        List<?> list = (List<?>) parsedObj;
        for (Object o : list) {
            try {
                if (o instanceof Map) {
                    Map<String, Object> studMap = (Map<String, Object>) o;
                    String id = studMap.get("studentId").toString();
                    String name = studMap.get("studentName").toString();
                    long createdAt = studMap.containsKey("createdAt") ? ((Number) studMap.get("createdAt")).longValue() : System.currentTimeMillis();
                    List<?> marksList = (List<?>) studMap.get("marks");
                    
                    InputValidator.validateStudentId(id);
                    InputValidator.validateName(name);
                    
                    double[] marks = new double[subjectNames.size()];
                    for (int i = 0; i < marks.length; i++) {
                        if (marksList != null && i < marksList.size()) {
                            marks[i] = ((Number) marksList.get(i)).doubleValue();
                        } else {
                            marks[i] = 0.0;
                        }
                    }
                    
                    Student s = new Student(id, name, marks);
                    s.setCreatedAt(new Timestamp(createdAt));
                    
                    if (studentDAO.exists(id)) {
                        if (skipExisting) {
                            summary.skipped++;
                            continue;
                        }
                        studentDAO.update(id, s);
                    } else {
                        studentDAO.insert(s);
                    }
                    summary.imported++;
                } else {
                    summary.invalid++;
                }
            } catch (Exception ex) {
                summary.invalid++;
                System.err.println("Skipped invalid JSON record: " + o + ". Error: " + ex.getMessage());
            }
        }

        summary.timeTakenMs = System.currentTimeMillis() - startTime;
        return summary;
    }

    public void exportPdf(Student student, Path path) throws Exception {
        int rank = getRank(student.getStudentId());
        CsvUtil.exportReportPdf(student, getSubjectNames(), rank, getStudentCount(), path);
    }

    public String buildReportCard(Student student) throws Exception {
        return CsvUtil.buildPlainReport(
            student, getSubjectNames(), getRank(student.getStudentId()), getStudentCount());
    }
}
