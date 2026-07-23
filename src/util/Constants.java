package util;

/**
 * Application-wide constants (branding, grading rules, default data paths).
 * Database credentials live in {@code database.properties} — never hardcode them here.
 */
public final class Constants {

    private Constants() {
    }

    public static final String APP_NAME = "Student Grade Tracker";
    public static final String APP_VERSION = "v1.0.0";
    public static final String APP_SUBTITLE = "Academic Performance Management System";
    public static final String APP_FOOTER = "Built with Java Swing | JDBC | MySQL";
    public static final String APP_AUTHOR = "Aniketh";
    public static final String APP_GITHUB = "https://github.com/ANIKETH915/StudentGradeTracker";


    /** Default subjects seeded only when the subjects table is empty. */
    public static final String[] DEFAULT_SUBJECT_NAMES = {
        "Mathematics", "Science", "English", "History", "Computer"
    };

    public static final double MAX_MARKS_PER_SUBJECT = 100.0;

    public static final String[] GRADE_ORDER = {"A+", "A", "B+", "B", "C", "D", "F"};
    public static final double PASS_PERCENTAGE = 40.0;

    private static final String APP_DIR_PATH;
    static {
        String userHome = System.getProperty("user.home");
        java.io.File docsDir = new java.io.File(userHome, "Documents");
        java.io.File appDir = new java.io.File(docsDir, "Student Grade Tracker");
        if (!appDir.exists()) {
            appDir.mkdirs();
        }
        APP_DIR_PATH = appDir.getAbsolutePath();
    }
    public static final String DEFAULT_CSV = APP_DIR_PATH + java.io.File.separator + "students_data.csv";
    public static final String BACKUP_CSV = APP_DIR_PATH + java.io.File.separator + "students_backup.csv";
}
