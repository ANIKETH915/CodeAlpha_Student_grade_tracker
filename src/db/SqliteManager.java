package db;

import storage.JsonUtil;
import util.Constants;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SqliteManager {

    private static SqliteManager instance;

    private final Path appDir;
    private final Path dbDir;
    private Path backupDir;
    private final Path settingsDir;

    private final Path dbFile;
    private final Path settingsFile;

    private final String dbUrl;

    // Settings
    private String theme = "light";
    private boolean autoBackup = true;
    private String backupLocation = "";

    private SqliteManager() {
        String userHome = System.getProperty("user.home");
        this.appDir = Path.of(userHome, "StudentGradeTracker");
        this.dbDir = appDir.resolve("data");
        this.backupDir = appDir.resolve("backups");
        this.settingsDir = appDir.resolve("settings");

        this.dbFile = dbDir.resolve("student_tracker.db");
        this.settingsFile = settingsDir.resolve("settings.json");

        this.dbUrl = "jdbc:sqlite:" + dbFile.toAbsolutePath().toString().replace('\\', '/');
        this.backupLocation = backupDir.toAbsolutePath().toString();

        initializeDirectories();
    }

    public static synchronized SqliteManager getInstance() {
        if (instance == null) {
            instance = new SqliteManager();
            instance.loadSettings();
            instance.initializeDatabase();
        }
        return instance;
    }

    private void initializeDirectories() {
        try {
            Files.createDirectories(appDir);
            Files.createDirectories(dbDir);
            Files.createDirectories(backupDir);
            Files.createDirectories(settingsDir);
        } catch (IOException e) {
            System.err.println("[SQLite] Failed to create directories: " + e.getMessage());
        }
    }

    public Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found on classpath", e);
        }
        org.sqlite.SQLiteConfig config = new org.sqlite.SQLiteConfig();
        config.enforceForeignKeys(true);
        return DriverManager.getConnection(dbUrl, config.toProperties());
    }

    private void initializeDatabase() {
        String createStudents = """
            CREATE TABLE IF NOT EXISTS students (
                student_id TEXT PRIMARY KEY,
                student_name TEXT NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            );
            """;

        String createSubjects = """
            CREATE TABLE IF NOT EXISTS subjects (
                subject_id INTEGER PRIMARY KEY AUTOINCREMENT,
                subject_name TEXT NOT NULL UNIQUE,
                display_order INTEGER NOT NULL DEFAULT 0
            );
            """;

        String createMarks = """
            CREATE TABLE IF NOT EXISTS student_marks (
                mark_id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id TEXT NOT NULL,
                subject_id INTEGER NOT NULL,
                marks REAL NOT NULL,
                UNIQUE(student_id, subject_id),
                FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
                FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE RESTRICT ON UPDATE CASCADE
            );
            """;

        String createResults = """
            CREATE TABLE IF NOT EXISTS student_results (
                result_id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id TEXT NOT NULL UNIQUE,
                total REAL NOT NULL,
                average REAL NOT NULL,
                percentage REAL NOT NULL,
                highest_marks REAL NOT NULL,
                lowest_marks REAL NOT NULL,
                grade TEXT NOT NULL,
                status TEXT NOT NULL,
                FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE
            );
            """;

        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {
            
            // Enable Foreign Keys in SQLite
            st.execute("PRAGMA foreign_keys = ON;");

            st.execute(createStudents);
            st.execute(createSubjects);
            st.execute(createMarks);
            st.execute(createResults);

            // Seed default subjects if empty
            seedDefaultSubjects(conn);

        } catch (SQLException e) {
            // Database initialization exception handled silently
        }
    }

    private void seedDefaultSubjects(Connection conn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM subjects";
        try (Statement st = conn.createStatement();
             var rs = st.executeQuery(checkSql)) {
            if (rs.next() && rs.getInt(1) > 0) {
                return; // Subjects already present
            }
        }

        String insertSql = "INSERT INTO subjects (subject_name, display_order) VALUES ('%s', %d);";
        try (Statement st = conn.createStatement()) {
            for (int i = 0; i < Constants.DEFAULT_SUBJECT_NAMES.length; i++) {
                st.addBatch(String.format(insertSql, Constants.DEFAULT_SUBJECT_NAMES[i], i + 1));
            }
            st.executeBatch();
        }
    }

    public synchronized void backupDatabase() {
        if (!Files.exists(dbFile)) {
            return;
        }
        try {
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            Path targetBackupDir = Path.of(backupLocation);
            Files.createDirectories(targetBackupDir);
            Path backupPath = targetBackupDir.resolve("student_tracker_backup_" + timestamp + ".db");
            Files.copy(dbFile, backupPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // Backup exception handled silently
        }
    }

    public void loadSettings() {
        if (!Files.exists(settingsFile)) {
            saveSettings();
            return;
        }
        try {
            String content = Files.readString(settingsFile);
            Object parsedObj = JsonUtil.parse(content);
            if (parsedObj instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) parsedObj;
                if (map.containsKey("theme")) {
                    this.theme = map.get("theme").toString();
                }
                if (map.containsKey("autoBackup")) {
                    this.autoBackup = Boolean.parseBoolean(map.get("autoBackup").toString());
                }
                if (map.containsKey("backupLocation")) {
                    this.backupLocation = map.get("backupLocation").toString();
                    this.backupDir = Path.of(this.backupLocation);
                }
            }
        } catch (Exception e) {
            System.err.println("[SQLite] Error loading settings, resetting to defaults: " + e.getMessage());
            saveSettings();
        }
    }

    public void saveSettings() {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("theme", this.theme);
            map.put("autoBackup", this.autoBackup);
            map.put("backupLocation", this.backupLocation);
            String json = JsonUtil.serialize(map);
            Files.writeString(settingsFile, json);
        } catch (Exception e) {
            System.err.println("[SQLite] Error saving settings: " + e.getMessage());
        }
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
        saveSettings();
    }

    public boolean isAutoBackup() {
        return autoBackup;
    }

    public void setAutoBackup(boolean autoBackup) {
        this.autoBackup = autoBackup;
        saveSettings();
    }

    public String getBackupLocation() {
        return backupLocation;
    }

    public void setBackupLocation(String backupLocation) {
        this.backupLocation = backupLocation;
        this.backupDir = Path.of(backupLocation);
        saveSettings();
    }

    public Path getDbFile() {
        return dbFile;
    }
}
