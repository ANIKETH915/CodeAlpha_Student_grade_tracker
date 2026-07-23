package dao;

import db.DatabaseConnection;
import model.Result;
import model.Student;
import model.Subject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access for students and student_marks (joined reads).
 */
public class StudentDAO {

    private final ResultDAO resultDAO = new ResultDAO();
    private final SubjectDAO subjectDAO = new SubjectDAO();

    public boolean exists(String studentId) throws SQLException {
        String sql = "SELECT 1 FROM students WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insert(Student student) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try {
            conn.setAutoCommit(false);
            String insertStudent = "INSERT INTO students (student_id, student_name) VALUES (?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertStudent)) {
                ps.setString(1, student.getStudentId());
                ps.setString(2, student.getStudentName());
                ps.executeUpdate();
            }
            List<Subject> subjects = subjectDAO.findAll(conn);
            insertMarks(conn, student.getStudentId(), student.getMarks(), subjects);
            Result result = Result.fromMarks(student.getMarks());
            result.setStudentId(student.getStudentId());
            resultDAO.upsert(conn, result);
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            closeQuietly(conn);
        }
    }

    public void update(String originalId, Student student) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            if (!originalId.equalsIgnoreCase(student.getStudentId())) {
                String rename = "UPDATE students SET student_id = ?, student_name = ? WHERE student_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(rename)) {
                    ps.setString(1, student.getStudentId());
                    ps.setString(2, student.getStudentName());
                    ps.setString(3, originalId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Student not found: " + originalId);
                    }
                }
            } else {
                String updateName = "UPDATE students SET student_name = ? WHERE student_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateName)) {
                    ps.setString(1, student.getStudentName());
                    ps.setString(2, originalId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Student not found: " + originalId);
                    }
                }
            }

            String deleteMarks = "DELETE FROM student_marks WHERE student_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(deleteMarks)) {
                ps.setString(1, student.getStudentId());
                ps.executeUpdate();
            }
            List<Subject> subjects = subjectDAO.findAll(conn);
            insertMarks(conn, student.getStudentId(), student.getMarks(), subjects);

            Result result = Result.fromMarks(student.getMarks());
            result.setStudentId(student.getStudentId());
            resultDAO.upsert(conn, result);
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            closeQuietly(conn);
        }
    }

    public void delete(String studentId) throws SQLException {
        String sql = "DELETE FROM students WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Student not found: " + studentId);
            }
        }
    }

    public Student findById(String studentId) throws SQLException {
        String sql = """
            SELECT s.student_id, s.student_name, s.created_at,
                   r.total, r.average, r.percentage, r.highest_marks, r.lowest_marks, r.grade, r.status, r.result_id
            FROM students s
            LEFT JOIN student_results r ON s.student_id = r.student_id
            WHERE s.student_id = ?
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Student student = mapStudent(rs);
                student.setMarks(loadMarks(conn, studentId));
                return student;
            }
        }
    }

    public List<Student> search(String query, String gradeFilter, String statusFilter, String sortOption)
            throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT s.student_id, s.student_name, s.created_at,
                   r.total, r.average, r.percentage, r.highest_marks, r.lowest_marks, r.grade, r.status, r.result_id
            FROM students s
            LEFT JOIN student_results r ON s.student_id = r.student_id
            WHERE 1=1
            """);
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(s.student_id) LIKE ? OR LOWER(s.student_name) LIKE ?"
                + " OR LOWER(IFNULL(r.grade,'')) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (gradeFilter != null && !gradeFilter.isBlank() && !"All Grades".equals(gradeFilter)) {
            sql.append(" AND r.grade = ?");
            params.add(gradeFilter);
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"All Status".equals(statusFilter)) {
            sql.append(" AND r.status = ?");
            params.add(statusFilter);
        }

        sql.append(switch (sortOption == null ? "Name" : sortOption) {
            case "Percentage" -> " ORDER BY r.percentage DESC";
            case "Average" -> " ORDER BY r.average DESC";
            case "Highest Marks" -> " ORDER BY r.highest_marks DESC";
            case "Lowest Marks" -> " ORDER BY r.lowest_marks ASC";
            default -> " ORDER BY s.student_name ASC";
        });

        List<Student> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Student student = mapStudent(rs);
                    student.setMarks(loadMarks(conn, student.getStudentId()));
                    list.add(student);
                }
            }
        }
        assignRanks(list);
        return list;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM students";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public List<Student> topPerformers(int limit) throws SQLException {
        return rankedLimit(limit, true);
    }

    public List<Student> bottomPerformers(int limit) throws SQLException {
        return rankedLimit(limit, false);
    }

    public Student highestScorer() throws SQLException {
        List<Student> list = topPerformers(1);
        return list.isEmpty() ? null : list.get(0);
    }

    public Student lowestScorer() throws SQLException {
        List<Student> list = bottomPerformers(1);
        return list.isEmpty() ? null : list.get(0);
    }

    public Map<String, Double> subjectAverages() throws SQLException {
        String sql = """
            SELECT sub.subject_name, AVG(m.marks) AS avg_marks
            FROM subjects sub
            LEFT JOIN student_marks m ON sub.subject_id = m.subject_id
            GROUP BY sub.subject_id, sub.subject_name, sub.display_order
            ORDER BY sub.display_order ASC, sub.subject_id ASC
            """;
        Map<String, Double> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("subject_name"), rs.getDouble("avg_marks"));
            }
        }
        return map;
    }

    public int getRank(String studentId) throws SQLException {
        String sql = """
            SELECT 1 + COUNT(*) FROM student_results r
            WHERE r.percentage > (SELECT percentage FROM student_results WHERE student_id = ?)
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /** Recompute aggregates for every student from current marks (after subject changes). */
    public void recalculateAllResults(Connection conn) throws SQLException {
        String idsSql = "SELECT student_id FROM students";
        List<String> ids = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(idsSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString(1));
            }
        }
        for (String id : ids) {
            double[] marks = loadMarks(conn, id);
            Result result = Result.fromMarks(marks);
            result.setStudentId(id);
            resultDAO.upsert(conn, result);
        }
    }

    private List<Student> rankedLimit(int limit, boolean top) throws SQLException {
        String order = top ? "DESC" : "ASC";
        String sql = """
            SELECT s.student_id, s.student_name, s.created_at,
                   r.total, r.average, r.percentage, r.highest_marks, r.lowest_marks, r.grade, r.status, r.result_id
            FROM students s
            INNER JOIN student_results r ON s.student_id = r.student_id
            ORDER BY r.percentage %s
            LIMIT ?
            """.formatted(order);
        List<Student> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Student student = mapStudent(rs);
                    student.setMarks(loadMarks(conn, student.getStudentId()));
                    list.add(student);
                }
            }
        }
        return list;
    }

    private void insertMarks(Connection conn, String studentId, double[] marks, List<Subject> subjects)
            throws SQLException {
        if (subjects.isEmpty()) {
            throw new SQLException("No subjects configured. Add subjects in Settings before saving students.");
        }
        if (marks == null || marks.length != subjects.size()) {
            throw new SQLException("Mark count does not match configured subjects.");
        }
        String sql = "INSERT INTO student_marks (student_id, subject_id, marks) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < subjects.size(); i++) {
                ps.setString(1, studentId);
                ps.setInt(2, subjects.get(i).getSubjectId());
                ps.setDouble(3, marks[i]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private double[] loadMarks(Connection conn, String studentId) throws SQLException {
        List<Subject> subjects = subjectDAO.findAll(conn);
        double[] marks = new double[subjects.size()];
        if (subjects.isEmpty()) {
            return marks;
        }
        Map<Integer, Integer> idToIndex = new LinkedHashMap<>();
        for (int i = 0; i < subjects.size(); i++) {
            idToIndex.put(subjects.get(i).getSubjectId(), i);
        }
        String sql = "SELECT subject_id, marks FROM student_marks WHERE student_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer idx = idToIndex.get(rs.getInt("subject_id"));
                    if (idx != null) {
                        marks[idx] = rs.getDouble("marks");
                    }
                }
            }
        }
        return marks;
    }

    private Student mapStudent(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setStudentId(rs.getString("student_id"));
        s.setStudentName(rs.getString("student_name"));
        s.setCreatedAt(rs.getTimestamp("created_at"));
        Result r = new Result();
        r.setResultId(rs.getInt("result_id"));
        r.setStudentId(s.getStudentId());
        r.setTotal(rs.getDouble("total"));
        r.setAverage(rs.getDouble("average"));
        r.setPercentage(rs.getDouble("percentage"));
        r.setHighestMarks(rs.getDouble("highest_marks"));
        r.setLowestMarks(rs.getDouble("lowest_marks"));
        r.setGrade(rs.getString("grade"));
        r.setStatus(rs.getString("status"));
        s.setResult(r);
        return s;
    }

    private void assignRanks(List<Student> list) throws SQLException {
        for (Student s : list) {
            s.setRank(getRank(s.getStudentId()));
        }
    }

    /** Restores autoCommit and always closes the connection. */
    private static void closeQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            System.err.println("[DB] Failed to restore autoCommit: " + e.getMessage());
        }
        try {
            conn.close();
        } catch (SQLException e) {
            System.err.println("[DB] Failed to close connection: " + e.getMessage());
        }
    }
}
