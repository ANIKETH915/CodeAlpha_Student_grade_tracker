package ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JComboBox;
import javax.swing.JComponent;

/**
 * Centralized light / dark theme — modern dashboard palette.
 */
public final class AppTheme {

    public enum Mode { LIGHT, DARK }

    public Mode mode = Mode.LIGHT;

    public Color primary;
    public Color primaryDark;
    public Color primarySoft;
    public Color accent;
    public Color success;
    public Color danger;
    public Color warning;
    public Color neutral;
    public Color background;
    public Color card;
    public Color border;
    public Color tableAlt;
    public Color tableHover;
    public Color text;
    public Color textMuted;
    public Color headerBg;
    public Color headerText;
    public Color fieldBg;
    public Color selection;
    public Color shadow;
    public Color progressTrack;

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BOLD_SMALL = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_STAT = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_STAT_SM = new Font("Segoe UI", Font.BOLD, 15);

    /** Safe max size — never use Integer.MAX_VALUE on combos (Windows L&F OOM). */
    public static final int CTRL_H = 36;

    public AppTheme() {
        applyLight();
    }

    public void toggle() {
        if (mode == Mode.LIGHT) applyDark();
        else applyLight();
    }

    public boolean isDark() {
        return mode == Mode.DARK;
    }

    public void applyLight() {
        mode = Mode.LIGHT;
        primary = new Color(0x25, 0x63, 0xEB);
        primaryDark = new Color(0x1D, 0x4E, 0xD8);
        primarySoft = new Color(0xEF, 0xF6, 0xFF);
        accent = new Color(0x25, 0x63, 0xEB);
        success = new Color(0x16, 0xA3, 0x4A);
        danger = new Color(0xDC, 0x26, 0x26);
        warning = new Color(0xF5, 0x9E, 0x0B);
        neutral = new Color(0x47, 0x55, 0x69);
        background = new Color(0xF1, 0xF5, 0xF9);
        card = Color.WHITE;
        border = new Color(0xE2, 0xE8, 0xF0);
        tableAlt = new Color(0xF8, 0xFA, 0xFC);
        tableHover = new Color(0xE0, 0xEA, 0xFF);
        text = new Color(0x1E, 0x29, 0x3B);
        textMuted = new Color(0x64, 0x74, 0x8B);
        headerBg = Color.WHITE;
        headerText = new Color(0x1E, 0x29, 0x3B);
        fieldBg = new Color(0xF8, 0xFA, 0xFC);
        selection = new Color(0xDB, 0xEA, 0xFE);
        shadow = new Color(15, 23, 42, 28);
        progressTrack = new Color(0xE2, 0xE8, 0xF0);
    }

    public void applyDark() {
        mode = Mode.DARK;
        primary = new Color(0x3B, 0x82, 0xF6);
        primaryDark = new Color(0x25, 0x63, 0xEB);
        primarySoft = new Color(0x1E, 0x3A, 0x5F);
        accent = new Color(0x60, 0xA5, 0xFA);
        success = new Color(0x22, 0xC5, 0x5E);
        danger = new Color(0xEF, 0x44, 0x44);
        warning = new Color(0xF5, 0x9E, 0x0B);
        neutral = new Color(0x94, 0xA3, 0xB8);
        background = new Color(0x0F, 0x17, 0x2A);
        card = new Color(0x1E, 0x29, 0x3B);
        border = new Color(0x33, 0x41, 0x55);
        tableAlt = new Color(0x27, 0x35, 0x4A);
        tableHover = new Color(0x1E, 0x3A, 0x5F);
        text = new Color(0xF1, 0xF5, 0xF9);
        textMuted = new Color(0x94, 0xA3, 0xB8);
        headerBg = new Color(0x1E, 0x29, 0x3B);
        headerText = new Color(0xF1, 0xF5, 0xF9);
        fieldBg = new Color(0x0F, 0x17, 0x2A);
        selection = new Color(0x1E, 0x3A, 0x5F);
        shadow = new Color(0, 0, 0, 80);
        progressTrack = new Color(0x33, 0x41, 0x55);
    }

    public Color[] chartColors() {
        return new Color[]{success, primary, new Color(0x7C, 0x3A, 0xED), accent, warning,
            new Color(0x0E, 0xA5, 0xE9), danger};
    }

    /** Prevent Windows L&F from painting combo skins at unbounded sizes. */
    public static void clampCombo(JComboBox<?> combo, int width) {
        Dimension d = new Dimension(width, CTRL_H);
        combo.setPreferredSize(d);
        combo.setMinimumSize(new Dimension(Math.min(80, width), CTRL_H));
        combo.setMaximumSize(d);
    }

    public static void clampHeight(JComponent c, int width, int height) {
        Dimension d = new Dimension(width, height);
        c.setPreferredSize(d);
        c.setMaximumSize(d);
        c.setMinimumSize(new Dimension(40, height));
    }
}
