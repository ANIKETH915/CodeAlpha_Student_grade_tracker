package db;

import util.Constants;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Reusable JDBC connection factory.
 * Credentials are read from {@link util.Constants} (single source of truth).
 *
 * <p>Callers should always close connections with try-with-resources:</p>
 * <pre>{@code
 * try (Connection conn = DatabaseConnection.getConnection()) { ... }
 * }</pre>
 */
public final class DatabaseConnection {

    private static final String DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";

    /** Server URL without a specific database (used for diagnostics / create-DB). */
    private static final String SERVER_URL =
        "jdbc:mysql://" + Constants.DB_HOST + ":" + Constants.DB_PORT
            + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private static volatile boolean driverLoaded;
    private static String driverError;

    static {
        try {
            Class.forName(DRIVER_CLASS);
            driverLoaded = true;
        } catch (ClassNotFoundException e) {
            driverLoaded = false;
            driverError = e.getMessage();
        }
    }

    private DatabaseConnection() {
    }

    /**
     * Opens a connection to {@link Constants#DB_NAME}.
     * Caller must close the connection (try-with-resources).
     */
    public static Connection getConnection() throws SQLException {
        ensureDriverLoaded();
        return DriverManager.getConnection(
            Constants.DB_URL, Constants.DB_USER, Constants.DB_PASSWORD);
    }

    /**
     * Full startup check: driver → server → credentials → database → tables.
     * May create the database if it is missing (does not drop existing data).
     */
    public static ConnectionResult connectWithDiagnostics() {
        ConnectionResult result = new ConnectionResult();

        if (!driverLoaded) {
            result.success = false;
            result.sqlState = "DRIVER";
            result.message = "MySQL JDBC driver not found on the classpath.\n\n"
                + "Fix: In IntelliJ → File → Project Structure → Libraries\n"
                + "Add: lib/mysql-connector-j-8.4.0.jar\n"
                + "Then Apply / OK and rebuild.\n\n"
                + "Detail: " + driverError;
            System.err.println("[DB] Driver missing: " + driverError);
            return result;
        }

        // 1) Authenticate against the MySQL server (no database selected yet)
        try (Connection serverConn = DriverManager.getConnection(
                SERVER_URL, Constants.DB_USER, Constants.DB_PASSWORD)) {

            result.serverReachable = true;
            System.out.println("[DB] Connected to MySQL server at "
                + Constants.DB_HOST + ":" + Constants.DB_PORT);

            // 2) Ensure database exists
            if (!databaseExists(serverConn, Constants.DB_NAME)) {
                System.out.println("[DB] Database '" + Constants.DB_NAME
                    + "' not found — creating it...");
                createDatabase(serverConn, Constants.DB_NAME);
                result.databaseCreated = true;
            } else {
                System.out.println("[DB] Database '" + Constants.DB_NAME + "' found.");
            }
        } catch (SQLException e) {
            e.printStackTrace(System.err);
            result.success = false;
            result.sqlState = e.getSQLState();
            result.errorCode = e.getErrorCode();
            result.exceptionMessage = e.getMessage();
            result.message = explainServerError(e);
            return result;
        }

        // 3) Connect to the application database and verify core tables
        try (Connection dbConn = getConnection()) {
            ensureCoreSchema(dbConn);
            result.success = true;
            result.message = result.databaseCreated
                ? "Connected. Database '" + Constants.DB_NAME + "' was created and initialized."
                : "Connected to MySQL database '" + Constants.DB_NAME + "'.";
            System.out.println("[DB] " + result.message);
            return result;
        } catch (SQLException e) {
            e.printStackTrace(System.err);
            result.success = false;
            result.sqlState = e.getSQLState();
            result.errorCode = e.getErrorCode();
            result.exceptionMessage = e.getMessage();
            result.message = explainDatabaseError(e);
            return result;
        }
    }

    /** @deprecated Prefer {@link #connectWithDiagnostics()} for startup. */
    @Deprecated
    public static boolean testConnection() {
        return connectWithDiagnostics().success;
    }

    private static void ensureDriverLoaded() throws SQLException {
        if (!driverLoaded) {
            throw new SQLException(
                "MySQL JDBC driver missing. Add lib/mysql-connector-j-8.4.0.jar to the classpath. "
                    + driverError,
                "DRIVER");
        }
    }

    private static boolean databaseExists(Connection conn, String dbName) throws SQLException {
        String sql = "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dbName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void createDatabase(Connection conn, String dbName) throws SQLException {
        // Database identifiers cannot be bound as PreparedStatement parameters.
        String sql = "CREATE DATABASE IF NOT EXISTS `" + sanitizeIdent(dbName) + "` "
            + "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    /**
     * Creates tables if missing (safe / idempotent — never drops data).
     */
    private static void ensureCoreSchema(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS students (
                    student_id   VARCHAR(20)  NOT NULL,
                    student_name VARCHAR(100) NOT NULL,
                    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (student_id),
                    INDEX idx_students_name (student_name)
                ) ENGINE=InnoDB
                """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS subjects (
                    subject_id   INT          NOT NULL AUTO_INCREMENT,
                    subject_name VARCHAR(50)  NOT NULL,
                    PRIMARY KEY (subject_id),
                    UNIQUE KEY uk_subjects_name (subject_name)
                ) ENGINE=InnoDB
                """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS student_marks (
                    mark_id    INT           NOT NULL AUTO_INCREMENT,
                    student_id VARCHAR(20)   NOT NULL,
                    subject_id INT           NOT NULL,
                    marks      DECIMAL(5,2)  NOT NULL,
                    PRIMARY KEY (mark_id),
                    UNIQUE KEY uk_student_subject (student_id, subject_id),
                    CONSTRAINT fk_marks_student
                        FOREIGN KEY (student_id) REFERENCES students (student_id)
                        ON DELETE CASCADE ON UPDATE CASCADE,
                    CONSTRAINT fk_marks_subject
                        FOREIGN KEY (subject_id) REFERENCES subjects (subject_id)
                        ON DELETE RESTRICT ON UPDATE CASCADE,
                    INDEX idx_marks_student (student_id),
                    INDEX idx_marks_subject (subject_id)
                ) ENGINE=InnoDB
                """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS student_results (
                    result_id      INT           NOT NULL AUTO_INCREMENT,
                    student_id     VARCHAR(20)   NOT NULL,
                    total          DECIMAL(8,2)  NOT NULL,
                    average        DECIMAL(8,2)  NOT NULL,
                    percentage     DECIMAL(8,2)  NOT NULL,
                    highest_marks  DECIMAL(5,2)  NOT NULL,
                    lowest_marks   DECIMAL(5,2)  NOT NULL,
                    grade          VARCHAR(5)    NOT NULL,
                    status         VARCHAR(10)   NOT NULL,
                    PRIMARY KEY (result_id),
                    UNIQUE KEY uk_results_student (student_id),
                    CONSTRAINT fk_results_student
                        FOREIGN KEY (student_id) REFERENCES students (student_id)
                        ON DELETE CASCADE ON UPDATE CASCADE,
                    INDEX idx_results_grade (grade),
                    INDEX idx_results_status (status),
                    INDEX idx_results_percentage (percentage)
                ) ENGINE=InnoDB
                """);
        }

        // Seed default subjects when empty
        String countSql = "SELECT COUNT(*) FROM subjects";
        try (PreparedStatement ps = conn.prepareStatement(countSql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            if (rs.getInt(1) == 0) {
                String insert = "INSERT INTO subjects (subject_id, subject_name) VALUES (?, ?)";
                try (PreparedStatement ips = conn.prepareStatement(insert)) {
                    for (int i = 0; i < Constants.SUBJECT_NAMES.length; i++) {
                        ips.setInt(1, i + 1);
                        ips.setString(2, Constants.SUBJECT_NAMES[i]);
                        ips.addBatch();
                    }
                    ips.executeBatch();
                }
                System.out.println("[DB] Seeded default subjects.");
            }
        }
    }

    private static String sanitizeIdent(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Invalid database name: " + name);
        }
        return name;
    }

    private static String explainServerError(SQLException e) {
        int code = e.getErrorCode();
        String msg = e.getMessage() == null ? "" : e.getMessage();

        if (code == 1045 || msg.toLowerCase().contains("access denied")) {
            return "MySQL rejected the username or password (Access denied).\n\n"
                + "Configured user : " + Constants.DB_USER + "\n"
                + "Host / port     : " + Constants.DB_HOST + ":" + Constants.DB_PORT + "\n\n"
                + "Fix: Update DB_USER / DB_PASSWORD in util.Constants.java\n"
                + "to match your MySQL root (or app) account.\n\n"
                + "SQLException: " + msg;
        }
        if (code == 0 && (msg.contains("Communications link failure")
                || msg.contains("Connection refused")
                || msg.contains("connect timed out"))) {
            return "Cannot reach MySQL server — service may be stopped.\n\n"
                + "Target: " + Constants.DB_HOST + ":" + Constants.DB_PORT + "\n\n"
                + "Fix (Windows):\n"
                + "  1. Open Services (services.msc)\n"
                + "  2. Start 'MySQL80' (or your MySQL service)\n"
                + "  3. Restart this application\n\n"
                + "SQLException: " + msg;
        }
        return "Failed to connect to MySQL server.\n\n"
            + "URL      : " + SERVER_URL + "\n"
            + "User     : " + Constants.DB_USER + "\n"
            + "SQLState : " + e.getSQLState() + "\n"
            + "ErrorCode: " + code + "\n\n"
            + "SQLException: " + msg;
    }

    private static String explainDatabaseError(SQLException e) {
        int code = e.getErrorCode();
        String msg = e.getMessage() == null ? "" : e.getMessage();

        if (code == 1049 || msg.toLowerCase().contains("unknown database")) {
            return "Database '" + Constants.DB_NAME + "' does not exist.\n\n"
                + "Fix: Import the schema script:\n"
                + "  mysql -u root -p < database/database.sql\n"
                + "Or re-run the app (it can auto-create an empty schema).\n\n"
                + "SQLException: " + msg;
        }
        return "Connected to MySQL server, but failed opening database '"
            + Constants.DB_NAME + "'.\n\n"
            + "JDBC URL : " + Constants.DB_URL + "\n"
            + "SQLState : " + e.getSQLState() + "\n"
            + "ErrorCode: " + code + "\n\n"
            + "SQLException: " + msg;
    }

    /**
     * Result of a diagnostic connection attempt.
     */
    public static final class ConnectionResult {
        public boolean success;
        public boolean serverReachable;
        public boolean databaseCreated;
        public String message = "";
        public String exceptionMessage;
        public String sqlState;
        public int errorCode;

        @Override
        public String toString() {
            return message;
        }
    }
}
