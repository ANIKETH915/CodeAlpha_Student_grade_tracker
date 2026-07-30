package dao;

import db.SqliteManager;
import model.Result;
import util.Constants;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ResultDAO {

    public void upsert(Connection conn, Result result) throws SQLException {
        String sql = """
            INSERT INTO student_results
              (student_id, total, average, percentage, highest_marks, lowest_marks, grade, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(student_id) DO UPDATE SET
              total = excluded.total,
              average = excluded.average,
              percentage = excluded.percentage,
              highest_marks = excluded.highest_marks,
              lowest_marks = excluded.lowest_marks,
              grade = excluded.grade,
              status = excluded.status
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, result.getStudentId());
            ps.setDouble(2, result.getTotal());
            ps.setDouble(3, result.getAverage());
            ps.setDouble(4, result.getPercentage());
            ps.setDouble(5, result.getHighestMarks());
            ps.setDouble(6, result.getLowestMarks());
            ps.setString(7, result.getGrade());
            ps.setString(8, result.getStatus());
            ps.executeUpdate();
        }
    }

    public Result findByStudentId(String studentId) throws SQLException {
        String sql = """
            SELECT result_id, student_id, total, average, percentage,
                   highest_marks, lowest_marks, grade, status
            FROM student_results WHERE student_id = ?
            """;
        try (Connection conn = SqliteManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return map(rs);
            }
        }
    }

    public Map<String, Integer> gradeDistribution() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String g : Constants.GRADE_ORDER) {
            map.put(g, 0);
        }
        String sql = "SELECT grade, COUNT(*) AS cnt FROM student_results GROUP BY grade";
        try (Connection conn = SqliteManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("grade"), rs.getInt("cnt"));
            }
        }
        return map;
    }

    public double classAverage() throws SQLException {
        String sql = "SELECT AVG(percentage) FROM student_results";
        try (Connection conn = SqliteManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getDouble(1);
            }
        }
        return 0.0;
    }

    private Result map(ResultSet rs) throws SQLException {
        Result r = new Result();
        r.setResultId(rs.getInt("result_id"));
        r.setStudentId(rs.getString("student_id"));
        r.setTotal(rs.getDouble("total"));
        r.setAverage(rs.getDouble("average"));
        r.setPercentage(rs.getDouble("percentage"));
        r.setHighestMarks(rs.getDouble("highest_marks"));
        r.setLowestMarks(rs.getDouble("lowest_marks"));
        r.setGrade(rs.getString("grade"));
        r.setStatus(rs.getString("status"));
        return r;
    }
}
