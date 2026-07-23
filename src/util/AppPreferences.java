package util;

import java.util.prefs.Preferences;

/**
 * Lightweight user preferences (first-run welcome, etc.).
 */
public final class AppPreferences {

    private static final Preferences PREFS =
        Preferences.userRoot().node("student_grade_tracker");

    private static final String KEY_SHOW_WELCOME = "show_welcome";

    private AppPreferences() {
    }

    public static boolean shouldShowWelcome() {
        return PREFS.getBoolean(KEY_SHOW_WELCOME, true);
    }

    public static void setShowWelcome(boolean show) {
        PREFS.putBoolean(KEY_SHOW_WELCOME, show);
    }
}
