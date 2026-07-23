package dao;

import db.DatabaseConnection;
import model.Subject;
import util.Constants;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access for the subjects table (dynamic subject catalog).
 */
public class SubjectDAO {

    public List<Subject> findAll() throws SQLException {
        String sql = """
            SELECT subject_id, subject_name, display_order
            FROM subjects
            ORDER BY display_order ASC, subject_id ASC
            """;
        List<Subject> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public List<Subject> findAll(Connection conn) throws SQLException {
        String sql = """
            SELECT subject_id, subject_name, display_order
            FROM subjects
            ORDER BY display_order ASC, subject_id ASC
            """;
        List<Subject> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    /** Seeds default subjects when the table is empty. */
    public void ensureDefaults() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            ensureDefaults(conn);
        }
    }

    public void ensureDefaults(Connection conn) throws SQLException {
        String countSql = "SELECT COUNT(*) FROM subjects";
        try (PreparedStatement countPs = conn.prepareStatement(countSql);
             ResultSet rs = countPs.executeQuery()) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }
        String insert = "INSERT INTO subjects (subject_name, display_order) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insert)) {
            for (int i = 0; i < Constants.DEFAULT_SUBJECT_NAMES.length; i++) {
                ps.setString(1, Constants.DEFAULT_SUBJECT_NAMES[i]);
                ps.setInt(2, i + 1);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public int insert(Connection conn, String name, int displayOrder) throws SQLException {
        String sql = "INSERT INTO subjects (subject_name, display_order) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt(2, displayOrder);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to insert subject: " + name);
    }

    public void updateName(Connection conn, int subjectId, String name) throws SQLException {
        String sql = "UPDATE subjects SET subject_name = ? WHERE subject_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, subjectId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Subject not found: " + subjectId);
            }
        }
    }

    public void updateDisplayOrder(Connection conn, int subjectId, int displayOrder) throws SQLException {
        String sql = "UPDATE subjects SET display_order = ? WHERE subject_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, displayOrder);
            ps.setInt(2, subjectId);
            ps.executeUpdate();
        }
    }

    public void delete(Connection conn, int subjectId) throws SQLException {
        // Marks must be removed first (FK RESTRICT)
        String delMarks = "DELETE FROM student_marks WHERE subject_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(delMarks)) {
            ps.setInt(1, subjectId);
            ps.executeUpdate();
        }
        String delSub = "DELETE FROM subjects WHERE subject_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(delSub)) {
            ps.setInt(1, subjectId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Subject not found: " + subjectId);
            }
        }
    }

    public void insertDefaultMarksForAllStudents(Connection conn, int subjectId) throws SQLException {
        String sql = """
            INSERT INTO student_marks (student_id, subject_id, marks)
            SELECT student_id, ?, 0 FROM students
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            ps.executeUpdate();
        }
    }

    public boolean nameExists(Connection conn, String name, Integer excludeId) throws SQLException {
        String sql = excludeId == null
            ? "SELECT 1 FROM subjects WHERE LOWER(subject_name) = LOWER(?)"
            : "SELECT 1 FROM subjects WHERE LOWER(subject_name) = LOWER(?) AND subject_id <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Subject map(ResultSet rs) throws SQLException {
        return new Subject(
            rs.getInt("subject_id"),
            rs.getString("subject_name"),
            rs.getInt("display_order"));
    }
}
