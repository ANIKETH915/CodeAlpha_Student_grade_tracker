package service;

import dao.StudentDAO;
import dao.SubjectDAO;
import db.DatabaseConnection;
import model.Subject;
import util.InputValidator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Business logic for dynamic subject management.
 */
public class SubjectService {

    private final SubjectDAO subjectDAO = new SubjectDAO();
    private final StudentDAO studentDAO = new StudentDAO();

    private List<Subject> cache = List.of();

    public void initialize() throws SQLException {
        subjectDAO.ensureDefaults();
        reloadCache();
    }

    public synchronized void reloadCache() throws SQLException {
        cache = List.copyOf(subjectDAO.findAll());
    }

    public synchronized List<Subject> getSubjects() {
        return cache;
    }

    public synchronized List<String> getSubjectNames() {
        List<String> names = new ArrayList<>(cache.size());
        for (Subject s : cache) {
            names.add(s.getSubjectName());
        }
        return names;
    }

    public synchronized int getSubjectCount() {
        return cache.size();
    }

    /**
     * Persists the edited subject list from the management dialog.
     * Drafts with subjectId &lt;= 0 are treated as new subjects.
     */
    public void saveSubjects(List<Subject> drafts) throws SQLException {
        if (drafts == null || drafts.isEmpty()) {
            throw new IllegalArgumentException("At least one subject is required.");
        }

        Set<String> seen = new HashSet<>();
        for (Subject d : drafts) {
            InputValidator.validateSubjectName(d.getSubjectName());
            String key = d.getSubjectName().trim().toLowerCase();
            if (!seen.add(key)) {
                throw new IllegalArgumentException("Duplicate subject name: " + d.getSubjectName().trim());
            }
        }

        Connection conn = DatabaseConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            List<Subject> existing = subjectDAO.findAll(conn);
            Set<Integer> keepIds = new HashSet<>();
            for (Subject d : drafts) {
                if (d.getSubjectId() > 0) {
                    keepIds.add(d.getSubjectId());
                }
            }

            // Delete removed subjects (and their marks)
            for (Subject old : existing) {
                if (!keepIds.contains(old.getSubjectId())) {
                    subjectDAO.delete(conn, old.getSubjectId());
                }
            }

            // Upsert drafts in order
            for (int i = 0; i < drafts.size(); i++) {
                Subject d = drafts.get(i);
                String name = d.getSubjectName().trim();
                int order = i + 1;

                if (d.getSubjectId() <= 0) {
                    if (subjectDAO.nameExists(conn, name, null)) {
                        throw new IllegalArgumentException("Subject already exists: " + name);
                    }
                    int newId = subjectDAO.insert(conn, name, order);
                    subjectDAO.insertDefaultMarksForAllStudents(conn, newId);
                    d.setSubjectId(newId);
                } else {
                    if (subjectDAO.nameExists(conn, name, d.getSubjectId())) {
                        throw new IllegalArgumentException("Subject already exists: " + name);
                    }
                    subjectDAO.updateName(conn, d.getSubjectId(), name);
                    subjectDAO.updateDisplayOrder(conn, d.getSubjectId(), order);
                }
            }

            studentDAO.recalculateAllResults(conn);
            conn.commit();
        } catch (SQLException | RuntimeException ex) {
            try {
                conn.rollback();
            } catch (SQLException rollbackEx) {
                ex.addSuppressed(rollbackEx);
            }
            throw ex;
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignore) {
                System.err.println("[DB] Failed to restore autoCommit: " + ignore.getMessage());
            }
            try {
                conn.close();
            } catch (SQLException closeEx) {
                System.err.println("[DB] Failed to close connection: " + closeEx.getMessage());
            }
        }

        reloadCache();
    }
}
