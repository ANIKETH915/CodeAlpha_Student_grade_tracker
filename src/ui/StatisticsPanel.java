package ui;

import model.Student;
import util.Constants;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/**
 * Selected-student details: avatar, badges, mini stats, subject progress bars.
 */
public class StatisticsPanel extends JPanel {

    private final AppTheme theme;
    private final JLabel avatarLabel;
    private final JLabel nameLabel = new JLabel("Select a student");
    private final JLabel idLabel = new JLabel("ID: —");
    private final JLabel gradeBadge;
    private final JLabel statusBadge;
    private final JLabel totalLabel = new JLabel("—", SwingConstants.CENTER);
    private final JLabel avgLabel = new JLabel("—", SwingConstants.CENTER);
    private final JLabel pctLabel = new JLabel("—", SwingConstants.CENTER);
    private final JLabel highLabel = new JLabel("—", SwingConstants.CENTER);
    private final JLabel lowLabel = new JLabel("—", SwingConstants.CENTER);
    private final JProgressBar[] bars = new JProgressBar[Constants.SUBJECT_COUNT];
    private final JLabel[] barLabels = new JLabel[Constants.SUBJECT_COUNT];

    public StatisticsPanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(true);
        setPreferredSize(new Dimension(0, 220));
        setLayout(new BorderLayout(16, 8));
        putClientProperty("cardTitle", "Student Details");

        avatarLabel = new JLabel("--", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(theme.primary);
                g2.fillOval(4, 4, getWidth() - 8, getHeight() - 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatarLabel.setPreferredSize(new Dimension(64, 64));
        avatarLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        avatarLabel.setForeground(Color.WHITE);

        gradeBadge = badge("—", theme.purple);
        statusBadge = badge("—", theme.success);

        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        idLabel.setFont(AppTheme.FONT_SMALL);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        badges.add(gradeBadge);
        badges.add(statusBadge);

        JPanel idBlock = new JPanel(new GridLayout(3, 1, 0, 2));
        idBlock.setOpaque(false);
        idBlock.add(nameLabel);
        idBlock.add(idLabel);
        idBlock.add(badges);

        JPanel identity = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        identity.setOpaque(false);
        identity.add(avatarLabel);
        identity.add(idBlock);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        top.add(identity, BorderLayout.WEST);
        top.add(miniStats(), BorderLayout.CENTER);

        JPanel barsPanel = new JPanel(new GridLayout(Constants.SUBJECT_COUNT, 1, 0, 3));
        barsPanel.setOpaque(false);
        for (int i = 0; i < Constants.SUBJECT_COUNT; i++) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            barLabels[i] = new JLabel(Constants.SUBJECT_NAMES[i]);
            barLabels[i].setFont(AppTheme.FONT_BOLD_SMALL);
            barLabels[i].setPreferredSize(new Dimension(90, 18));
            bars[i] = new JProgressBar(0, 100);
            bars[i].setStringPainted(true);
            bars[i].setFont(AppTheme.FONT_SMALL);
            bars[i].setBorderPainted(false);
            row.add(barLabels[i], BorderLayout.WEST);
            row.add(bars[i], BorderLayout.CENTER);
            barsPanel.add(row);
        }

        add(top, BorderLayout.NORTH);
        add(barsPanel, BorderLayout.CENTER);
    }

    public void showStudent(Student s) {
        if (s == null) {
            clear();
            return;
        }
        avatarLabel.setText(initials(s.getStudentName()));
        nameLabel.setText(s.getStudentName());
        idLabel.setText("ID: " + s.getStudentId() + "   •   Rank #" + s.getRank());
        gradeBadge.setText(s.getGrade());
        gradeBadge.setBackground(theme.purple);
        statusBadge.setText(s.getStatus());
        statusBadge.setBackground("Pass".equals(s.getStatus()) ? theme.success : theme.danger);
        totalLabel.setText(fmt(s.getTotal()));
        avgLabel.setText(fmt(s.getAverage()));
        pctLabel.setText(String.format("%.1f%%", s.getPercentage()));
        highLabel.setText(fmt(s.getHighest()));
        lowLabel.setText(fmt(s.getLowest()));
        for (int i = 0; i < bars.length; i++) {
            int v = (int) Math.round(s.getMark(i));
            bars[i].setValue(v);
            bars[i].setString(v + "%");
        }
    }

    public void clear() {
        avatarLabel.setText("--");
        nameLabel.setText("Select a student");
        idLabel.setText("ID: —");
        gradeBadge.setText("—");
        statusBadge.setText("—");
        totalLabel.setText("—");
        avgLabel.setText("—");
        pctLabel.setText("—");
        highLabel.setText("—");
        lowLabel.setText("—");
        for (JProgressBar bar : bars) {
            bar.setValue(0);
            bar.setString("0%");
        }
    }

    public void applyTheme() {
        UiCards.styleCard(this, theme);
        nameLabel.setForeground(theme.text);
        idLabel.setForeground(theme.textMuted);
        Color[] colors = {theme.primary, theme.success, theme.purple, theme.warning, theme.accent};
        for (int i = 0; i < bars.length; i++) {
            bars[i].setForeground(colors[i]);
            bars[i].setBackground(theme.fieldBg);
            barLabels[i].setForeground(theme.textMuted);
        }
    }

    private JPanel miniStats() {
        JPanel row = new JPanel(new GridLayout(1, 5, 6, 0));
        row.setOpaque(false);
        row.add(chip("TOTAL", totalLabel, theme.primary));
        row.add(chip("AVERAGE", avgLabel, theme.accent));
        row.add(chip("PERCENT", pctLabel, theme.purple));
        row.add(chip("HIGHEST", highLabel, theme.success));
        row.add(chip("LOWEST", lowLabel, theme.warning));
        return row;
    }

    private JPanel chip(String title, JLabel value, Color accent) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(theme.fieldBg);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
            new EmptyBorder(4, 6, 4, 6)));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 9));
        t.setForeground(accent);
        value.setFont(new Font("Segoe UI", Font.BOLD, 13));
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JLabel badge(String text, Color bg) {
        JLabel b = new JLabel(text, SwingConstants.CENTER);
        b.setOpaque(true);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(AppTheme.FONT_BOLD_SMALL);
        b.setBorder(new EmptyBorder(4, 10, 4, 10));
        return b;
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.format("%.0f", v) : String.format("%.2f", v);
    }
}
