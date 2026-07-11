package dao;

import db.DatabaseConnection;
import model.Subject;
import util.Constants;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access for the subjects table.
 */
public class SubjectDAO {

    public List<Subject> findAll() throws SQLException {
        String sql = "SELECT subject_id, subject_name FROM subjects ORDER BY subject_id";
        List<Subject> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Subject(rs.getInt("subject_id"), rs.getString("subject_name")));
            }
        }
        return list;
    }

    /** Ensures the five default subjects exist (idempotent). */
    public void ensureDefaults() throws SQLException {
        String countSql = "SELECT COUNT(*) FROM subjects";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement countPs = conn.prepareStatement(countSql);
             ResultSet rs = countPs.executeQuery()) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }
        String insert = "INSERT INTO subjects (subject_id, subject_name) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(insert)) {
            for (int i = 0; i < Constants.SUBJECT_NAMES.length; i++) {
                ps.setInt(1, i + 1);
                ps.setString(2, Constants.SUBJECT_NAMES[i]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
