package util;

/**
 * Application-wide constants including JDBC credentials (single source of truth).
 * Update DB_USER / DB_PASSWORD to match your local MySQL installation.
 */
public final class Constants {

    private Constants() {
    }

    public static final String APP_NAME = "Student Grade Tracker";
    public static final String APP_VERSION = "v3.0.0";
    public static final String APP_SUBTITLE = "CodeAlpha Java Programming Internship  •  Task 1";

    // ---- JDBC (edit these for your machine) ----
    public static final String DB_HOST = "localhost";
    public static final String DB_PORT = "3306";
    public static final String DB_NAME = "student_grade_tracker";
    public static final String DB_USER = "root";
    public static final String DB_PASSWORD = "Aniketh@223";
    public static final String DB_URL =
        "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    public static final String[] SUBJECT_NAMES = {
        "Mathematics", "Science", "English", "History", "Computer"
    };
    public static final String[] SUBJECT_ICONS = {"∑", "⚗", "✎", "🏛", "💻"};
    public static final double MAX_MARKS_PER_SUBJECT = 100.0;
    public static final int SUBJECT_COUNT = SUBJECT_NAMES.length;
    public static final double MAX_TOTAL = SUBJECT_COUNT * MAX_MARKS_PER_SUBJECT;

    public static final String[] GRADE_ORDER = {"A+", "A", "B+", "B", "C", "D", "F"};
    public static final double PASS_PERCENTAGE = 40.0;

    public static final String DEFAULT_CSV = "students_data.csv";
    public static final String BACKUP_CSV = "students_backup.csv";
}
