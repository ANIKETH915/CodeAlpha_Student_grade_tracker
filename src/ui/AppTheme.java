package ui;

import java.awt.Color;
import java.awt.Font;

/**
 * Centralized light / dark theme palette for the dashboard.
 */
public final class AppTheme {

    public enum Mode { LIGHT, DARK }

    public Mode mode = Mode.LIGHT;

    public Color primary;
    public Color primaryDark;
    public Color accent;
    public Color purple;
    public Color success;
    public Color danger;
    public Color warning;
    public Color background;
    public Color card;
    public Color border;
    public Color tableAlt;
    public Color text;
    public Color textMuted;
    public Color headerGradientEnd;
    public Color fieldBg;
    public Color selection;

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_BOLD_SMALL = new Font("Segoe UI", Font.BOLD, 11);
    public static final Font FONT_STAT = new Font("Segoe UI", Font.BOLD, 18);

    public AppTheme() {
        applyLight();
    }

    public void toggle() {
        if (mode == Mode.LIGHT) {
            applyDark();
        } else {
            applyLight();
        }
    }

    public boolean isDark() {
        return mode == Mode.DARK;
    }

    public void applyLight() {
        mode = Mode.LIGHT;
        primary = new Color(25, 118, 210);
        primaryDark = new Color(13, 71, 161);
        accent = new Color(2, 136, 209);
        purple = new Color(123, 31, 162);
        success = new Color(46, 125, 50);
        danger = new Color(198, 40, 40);
        warning = new Color(245, 124, 0);
        background = new Color(240, 244, 250);
        card = Color.WHITE;
        border = new Color(210, 222, 235);
        tableAlt = new Color(232, 242, 252);
        text = new Color(33, 37, 41);
        textMuted = new Color(100, 112, 125);
        headerGradientEnd = new Color(94, 53, 177);
        fieldBg = new Color(248, 250, 253);
        selection = new Color(187, 222, 251);
    }

    public void applyDark() {
        mode = Mode.DARK;
        primary = new Color(66, 165, 245);
        primaryDark = new Color(21, 101, 192);
        accent = new Color(41, 182, 246);
        purple = new Color(186, 104, 200);
        success = new Color(102, 187, 106);
        danger = new Color(239, 83, 80);
        warning = new Color(255, 167, 38);
        background = new Color(18, 24, 38);
        card = new Color(30, 38, 56);
        border = new Color(55, 68, 90);
        tableAlt = new Color(38, 48, 70);
        text = new Color(230, 235, 245);
        textMuted = new Color(150, 160, 180);
        headerGradientEnd = new Color(74, 20, 140);
        fieldBg = new Color(24, 32, 48);
        selection = new Color(40, 80, 130);
    }

    public Color[] chartColors() {
        return new Color[]{
            new Color(46, 125, 50),
            new Color(25, 118, 210),
            new Color(123, 31, 162),
            new Color(2, 136, 209),
            new Color(245, 124, 0),
            new Color(255, 193, 7),
            new Color(198, 40, 40)
        };
    }
}
