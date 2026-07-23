package db;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Reusable JDBC connection factory.
 * Credentials are loaded from database.properties in the project root.
 *
 * <p>Callers should always close connections with try-with-resources:</p>
 * <pre>{@code
 * try (Connection conn = DatabaseConnection.getConnection()) { ... }
 * }</pre>
 */
public final class DatabaseConnection {

    private static final String DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";

    private static volatile boolean driverLoaded;
    private static String driverError;

    private static String dbUrl;
    private static String dbUser;
    private static String dbPassword;
    private static String serverUrl;
    private static String dbName;
    private static boolean configLoaded;
    private static String configError;

    static {
        // 1. Load Driver
        try {
            Class.forName(DRIVER_CLASS);
            driverLoaded = true;
        } catch (ClassNotFoundException e) {
            driverLoaded = false;
            driverError = e.getMessage();
        }

        // 2. Load Configuration
        File file = new File("database.properties");
        if (!file.exists()) {
            configLoaded = false;
            configError = "Configuration file 'database.properties' is missing in the project root.\n"
                + "Please create this file with db.url, db.user, and db.password properties.";
        } else {
            Properties props = new Properties();
            try (InputStream is = new FileInputStream(file)) {
                props.load(is);
                dbUrl = props.getProperty("db.url");
                dbUser = props.getProperty("db.user");
                dbPassword = props.getProperty("db.password");
                if (dbUrl == null || dbUser == null || dbPassword == null) {
                    configLoaded = false;
                    configError = "Configuration file 'database.properties' is invalid.\n"
                        + "Make sure db.url, db.user, and db.password properties are all defined.";
                } else {
                    configLoaded = true;
                    serverUrl = getServerUrl(dbUrl);
                    dbName = getDbName(dbUrl);
                }
            } catch (IOException e) {
                configLoaded = false;
                configError = "Failed to read 'database.properties': " + e.getMessage();
            }
        }
    }

    private DatabaseConnection() {
    }

    public static String getHost() { return getHost(dbUrl); }
    public static String getPort() { return getPort(dbUrl); }
    public static String getDbName() { return dbName; }
    public static String getUser() { return dbUser; }

    /**
     * Opens a connection to the configured database.
     * Caller must close the connection (try-with-resources).
     */
    public static Connection getConnection() throws SQLException {
        ensureDriverLoaded();
        if (!configLoaded) {
            throw new SQLException(configError, "CONFIG");
        }
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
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

        if (!configLoaded) {
            result.success = false;
            result.sqlState = "CONFIG";
            result.message = configError;
            System.err.println("[DB] Config error: " + configError);
            return result;
        }

        // 1) Authenticate against the MySQL server (no database selected yet)
        try (Connection serverConn = DriverManager.getConnection(
                serverUrl, dbUser, dbPassword)) {

            result.serverReachable = true;
            System.out.println("[DB] Connected to MySQL server at "
                + getHost(dbUrl) + ":" + getPort(dbUrl));

            // 2) Ensure database exists
            if (!databaseExists(serverConn, dbName)) {
                System.out.println("[DB] Database '" + dbName
                    + "' not found — creating it...");
                createDatabase(serverConn, dbName);
                result.databaseCreated = true;
            } else {
                System.out.println("[DB] Database '" + dbName + "' found.");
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
                ? "Connected. Database '" + dbName + "' was created and initialized."
                : "Connected to MySQL database '" + dbName + "'.";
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
                    subject_id    INT          NOT NULL AUTO_INCREMENT,
                    subject_name  VARCHAR(50)  NOT NULL,
                    display_order INT          NOT NULL DEFAULT 0,
                    PRIMARY KEY (subject_id),
                    UNIQUE KEY uk_subjects_name (subject_name)
                ) ENGINE=InnoDB
                """);

            // Migrate existing DBs that lack display_order
            try {
                st.executeUpdate("ALTER TABLE subjects ADD COLUMN display_order INT NOT NULL DEFAULT 0");
            } catch (SQLException ignored) {
                // column already exists
            }
            // Backfill order only for rows still at default 0
            try (ResultSet check = st.executeQuery(
                    "SELECT COUNT(*) FROM subjects WHERE display_order = 0")) {
                check.next();
                int zeros = check.getInt(1);
                try (ResultSet total = st.executeQuery("SELECT COUNT(*) FROM subjects")) {
                    total.next();
                    if (zeros > 0 && zeros == total.getInt(1)) {
                        st.executeUpdate("UPDATE subjects SET display_order = subject_id");
                    }
                }
            }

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
                String insert = "INSERT INTO subjects (subject_name, display_order) VALUES (?, ?)";
                try (PreparedStatement ips = conn.prepareStatement(insert)) {
                    String[] defaultSubjects = {"Mathematics", "Science", "English", "History", "Computer"};
                    for (int i = 0; i < defaultSubjects.length; i++) {
                        ips.setString(1, defaultSubjects[i]);
                        ips.setInt(2, i + 1);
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
                + "Configured user : " + dbUser + "\n"
                + "Host / port     : " + getHost(dbUrl) + ":" + getPort(dbUrl) + "\n\n"
                + "Fix: Update credentials in database.properties\n"
                + "to match your MySQL root (or app) account.\n\n"
                + "SQLException: " + msg;
        }
        if (code == 0 && (msg.contains("Communications link failure")
                || msg.contains("Connection refused")
                || msg.contains("connect timed out"))) {
            return "Cannot reach MySQL server — service may be stopped.\n\n"
                + "Target: " + getHost(dbUrl) + ":" + getPort(dbUrl) + "\n\n"
                + "Fix (Windows):\n"
                + "  1. Open Services (services.msc)\n"
                + "  2. Start 'MySQL80' (or your MySQL service)\n"
                + "  3. Restart this application\n\n"
                + "SQLException: " + msg;
        }
        return "Failed to connect to MySQL server.\n\n"
            + "URL      : " + serverUrl + "\n"
            + "User     : " + dbUser + "\n"
            + "SQLState : " + e.getSQLState() + "\n"
            + "ErrorCode: " + code + "\n\n"
            + "SQLException: " + msg;
    }

    private static String explainDatabaseError(SQLException e) {
        int code = e.getErrorCode();
        String msg = e.getMessage() == null ? "" : e.getMessage();

        if (code == 1049 || msg.toLowerCase().contains("unknown database")) {
            return "Database '" + dbName + "' does not exist.\n\n"
                + "Fix: The application will automatically create an empty schema on next run.\n\n"
                + "SQLException: " + msg;
        }
        return "Connected to MySQL server, but failed opening database '" + dbName + "'.\n\n"
            + "JDBC URL : " + dbUrl + "\n"
            + "SQLState : " + e.getSQLState() + "\n"
            + "ErrorCode: " + code + "\n\n"
            + "SQLException: " + msg;
    }

    private static String getServerUrl(String dbUrl) {
        if (dbUrl == null) return "";
        int schemeEnd = dbUrl.indexOf("//");
        if (schemeEnd == -1) return dbUrl;
        int dbStart = dbUrl.indexOf("/", schemeEnd + 2);
        if (dbStart == -1) dbStart = dbUrl.indexOf("?", schemeEnd + 2);
        if (dbStart == -1) return dbUrl;
        int queryStart = dbUrl.indexOf("?", dbStart);
        String query = queryStart != -1 ? dbUrl.substring(queryStart) : "";
        return dbUrl.substring(0, dbStart + 1) + query;
    }

    private static String getDbName(String dbUrl) {
        if (dbUrl == null) return "student_grade_tracker";
        try {
            int schemeEnd = dbUrl.indexOf("//");
            if (schemeEnd == -1) return "student_grade_tracker";
            int dbStart = dbUrl.indexOf("/", schemeEnd + 2);
            if (dbStart == -1) return "student_grade_tracker";
            int queryStart = dbUrl.indexOf("?", dbStart);
            return queryStart != -1 ? dbUrl.substring(dbStart + 1, queryStart) : dbUrl.substring(dbStart + 1);
        } catch (Exception e) {
            return "student_grade_tracker";
        }
    }

    private static String getHost(String dbUrl) {
        try {
            int schemeEnd = dbUrl.indexOf("//");
            if (schemeEnd == -1) return "localhost";
            int dbStart = dbUrl.indexOf("/", schemeEnd + 2);
            if (dbStart == -1) dbStart = dbUrl.indexOf("?", schemeEnd + 2);
            String hostPort = dbStart != -1 ? dbUrl.substring(schemeEnd + 2, dbStart) : dbUrl.substring(schemeEnd + 2);
            int colon = hostPort.indexOf(":");
            return colon != -1 ? hostPort.substring(0, colon) : hostPort;
        } catch (Exception e) {
            return "localhost";
        }
    }

    private static String getPort(String dbUrl) {
        try {
            int schemeEnd = dbUrl.indexOf("//");
            if (schemeEnd == -1) return "3306";
            int dbStart = dbUrl.indexOf("/", schemeEnd + 2);
            if (dbStart == -1) dbStart = dbUrl.indexOf("?", schemeEnd + 2);
            String hostPort = dbStart != -1 ? dbUrl.substring(schemeEnd + 2, dbStart) : dbUrl.substring(schemeEnd + 2);
            int colon = hostPort.indexOf(":");
            return colon != -1 ? hostPort.substring(colon + 1) : "3306";
        } catch (Exception e) {
            return "3306";
        }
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
