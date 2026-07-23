package ui;

import model.Student;
import model.Subject;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Selected student details — metrics, recent list, progress bars, remarks.
 */
@SuppressWarnings({"serial", "this-escape"})
public class StatisticsPanel extends JPanel {

    private final AppTheme theme;
    private final UiCards.ShadowCard card;
    private final JLabel avatarLabel;
    private final JLabel nameLabel = new JLabel("Select a student");
    private final JLabel idLabel = new JLabel("Student ID: —");
    private final JLabel titleLabel = new JLabel("Student Details");
    private final JLabel totalLabel = new JLabel("—");
    private final JLabel avgLabel = new JLabel("—");
    private final JLabel pctLabel = new JLabel("—");
    private final JLabel highLabel = new JLabel("—");
    private final JLabel lowLabel = new JLabel("—");
    private final JLabel gradeLabel = new JLabel("—");
    private final JLabel rankLabel = new JLabel("—");
    private final JLabel performanceLabel = new JLabel("—");
    private final List<AnimatedBar> bars = new ArrayList<>();
    private final List<JLabel> barLabels = new ArrayList<>();
    private JPanel barsPanel;
    private JPanel[] metricCards;
    private Timer animTimer;
    private final Color avatarColor = new Color(0x7C, 0x3A, 0xED);
    private List<Subject> subjects = List.of();

    public StatisticsPanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(false);
        setPreferredSize(new Dimension(0, 300));
        setMinimumSize(new Dimension(200, 180));
        setLayout(new BorderLayout());
        card = UiCards.createCard(theme);
        add(card, BorderLayout.CENTER);

        avatarLabel = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(avatarColor);
                int size = Math.min(getWidth(), getHeight()) - 4;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                g2.fillOval(x, y, size, size);

                String text = getText();
                if (text != null && !text.isEmpty()) {
                    g2.setColor(Color.WHITE);
                    g2.setFont(getFont());
                    java.awt.FontMetrics fm = g2.getFontMetrics();
                    int tx = x + (size - fm.stringWidth(text)) / 2;
                    int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(text, tx, ty);
                }
                g2.dispose();
            }
        };
        avatarLabel.setPreferredSize(new Dimension(72, 72));
        avatarLabel.setMinimumSize(new Dimension(72, 72));
        avatarLabel.setMaximumSize(new Dimension(72, 72));
        avatarLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        avatarLabel.setForeground(Color.WHITE);
        build();
    }


    public void setSubjects(List<Subject> subjects) {
        this.subjects = subjects == null ? List.of() : List.copyOf(subjects);
        rebuildBars();
        clear();
        applyTheme();
    }

    public void showStudent(Student s) {
        if (s == null) {
            clear();
            return;
        }
        avatarLabel.setText(initials(s.getStudentName()));
        nameLabel.setText(s.getStudentName());
        idLabel.setText("ID: " + s.getStudentId());
        rankLabel.setText(s.getRank() > 0 ? "#" + s.getRank() : "—");
        String level = performanceLevel(s.getPercentage());
        performanceLabel.setText(level);

        totalLabel.setText(fmt(s.getTotal()));
        avgLabel.setText(String.format("%.2f%%", s.getAverage()));
        pctLabel.setText(String.format("%.2f%%", s.getPercentage()));
        highLabel.setText(fmt(s.getHighest()));
        lowLabel.setText(fmt(s.getLowest()));
        gradeLabel.setText(s.getGrade());

        int[] targets = new int[bars.size()];
        for (int i = 0; i < bars.size(); i++) {
            targets[i] = (int) Math.round(s.getMark(i));
            String subject = i < subjects.size() ? subjects.get(i).getSubjectName() : "Subject";
            bars.get(i).setToolTipText(subject + ": " + targets[i] + " / 100 (" + targets[i] + "%)");
            barLabels.get(i).setToolTipText(subject + " marks");
        }
        animateBars(targets);
    }

    public void clear() {
        if (animTimer != null) animTimer.stop();
        avatarLabel.setText("--");
        nameLabel.setText("Select a student");
        idLabel.setText("Student ID: —");
        rankLabel.setText("—");
        performanceLabel.setText("—");
        totalLabel.setText("—");
        avgLabel.setText("—");
        pctLabel.setText("—");
        highLabel.setText("—");
        lowLabel.setText("—");
        gradeLabel.setText("—");
        for (int i = 0; i < bars.size(); i++) {
            bars.get(i).setValue(0);
            bars.get(i).setToolTipText(null);
        }
    }

    public void applyTheme() {
        UiCards.styleCard(card, theme);
        titleLabel.setForeground(theme.text);
        nameLabel.setForeground(theme.text);
        idLabel.setForeground(theme.textMuted);
        Color[] colors = {theme.success, theme.primary, avatarColor, theme.warning, theme.danger,
            new Color(0x0E, 0xA5, 0xE9)};
        for (int i = 0; i < bars.size(); i++) {
            bars.get(i).setBarColor(colors[i % colors.length]);
            bars.get(i).setTrackColor(theme.progressTrack);
            barLabels.get(i).setForeground(theme.textMuted);
            bars.get(i).repaint();
        }
        if (metricCards != null) {
            for (JPanel p : metricCards) UiCards.refreshMetricCard(p, theme);
        }
    }

    private void build() {
        JPanel body = new JPanel(new BorderLayout(12, 16));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(4, 10, 8, 10));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        JLabel icon = new JLabel("\uD83C\uDF93");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
        titleLabel.setFont(AppTheme.FONT_SECTION);
        titleRow.add(icon);
        titleRow.add(titleLabel);

        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        idLabel.setFont(AppTheme.FONT_SMALL);

        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));
        avatarLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        idLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        identity.add(avatarLabel);
        identity.add(Box.createVerticalStrut(10));
        identity.add(nameLabel);
        identity.add(Box.createVerticalStrut(4));
        identity.add(idLabel);

        JPanel metrics = new JPanel(new GridLayout(2, 4, 10, 8));
        metrics.setOpaque(false);
        metricCards = new JPanel[]{
            UiCards.metricCard("TOTAL", totalLabel, "primary", theme),
            UiCards.metricCard("AVERAGE", avgLabel, "accent", theme),
            UiCards.metricCard("PERCENTAGE", pctLabel, "warning", theme),
            UiCards.metricCard("GRADE", gradeLabel, "primary", theme),
            UiCards.metricCard("HIGHEST", highLabel, "success", theme),
            UiCards.metricCard("LOWEST", lowLabel, "danger", theme),
            UiCards.metricCard("RANK", rankLabel, "accent", theme),
            UiCards.metricCard("PERFORMANCE", performanceLabel, "success", theme)
        };
        for (JPanel mc : metricCards) {
            mc.setPreferredSize(new Dimension(0, 60));
            metrics.add(mc);
        }

        JPanel top = new JPanel(new BorderLayout(12, 8));
        top.setOpaque(false);
        top.add(identity, BorderLayout.WEST);
        top.add(metrics, BorderLayout.CENTER);

        class ScrollablePanel extends JPanel implements javax.swing.Scrollable {
            ScrollablePanel() {
                super(new GridLayout(0, 1, 0, 5));
            }
            @Override
            public Dimension getPreferredScrollableViewportSize() {
                return getPreferredSize();
            }
            @Override
            public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) {
                return 12;
            }
            @Override
            public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) {
                return 60;
            }
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
            @Override
            public boolean getScrollableTracksViewportHeight() {
                return false;
            }
        }
        barsPanel = new ScrollablePanel();
        barsPanel.setOpaque(false);

        JPanel mid = new JPanel(new BorderLayout(8, 0));
        mid.setOpaque(false);
        JScrollPane barsScroll = new JScrollPane(barsPanel);
        barsScroll.setBorder(null);
        barsScroll.setOpaque(false);
        barsScroll.getViewport().setOpaque(false);
        barsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        barsScroll.getVerticalScrollBar().setUnitIncrement(12);
        mid.add(barsScroll, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(titleRow, BorderLayout.NORTH);
        north.add(top, BorderLayout.CENTER);

        body.add(north, BorderLayout.NORTH);
        body.add(mid, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
    }



    private void rebuildBars() {
        barsPanel.removeAll();
        bars.clear();
        barLabels.clear();
        Color[] colors = {theme.success, theme.primary, avatarColor, theme.warning, theme.danger,
            new Color(0x0E, 0xA5, 0xE9)};
        for (int i = 0; i < subjects.size(); i++) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            JLabel label = new JLabel(subjects.get(i).getSubjectName());
            label.setFont(AppTheme.FONT_BOLD_SMALL);
            label.setPreferredSize(new Dimension(100, 20));
            AnimatedBar bar = new AnimatedBar(colors[i % colors.length], theme.progressTrack);
            barLabels.add(label);
            bars.add(bar);
            row.add(label, BorderLayout.WEST);
            row.add(bar, BorderLayout.CENTER);
            barsPanel.add(row);
        }
        barsPanel.setLayout(new GridLayout(Math.max(subjects.size(), 1), 1, 0, 5));
        barsPanel.revalidate();
        barsPanel.repaint();
    }

    private void animateBars(int[] targets) {
        if (animTimer != null) animTimer.stop();
        if (targets.length == 0) return;
        final int[] current = new int[targets.length];
        for (int i = 0; i < bars.size(); i++) current[i] = bars.get(i).getValue();
        animTimer = new Timer(16, e -> {
            boolean done = true;
            for (int i = 0; i < targets.length; i++) {
                if (current[i] < targets[i]) {
                    current[i] = Math.min(targets[i], current[i] + Math.max(1, (targets[i] - current[i]) / 6));
                    done = false;
                } else if (current[i] > targets[i]) {
                    current[i] = Math.max(targets[i], current[i] - Math.max(1, (current[i] - targets[i]) / 6));
                    done = false;
                }
                bars.get(i).setValue(current[i]);
            }
            if (done) ((Timer) e.getSource()).stop();
        });
        animTimer.start();
    }

    private static String performanceLevel(double pct) {
        if (pct >= 85) return "Excellent";
        if (pct >= 70) return "Good";
        if (pct >= 50) return "Average";
        return "Needs Improvement";
    }

    private static String remarksFor(double pct, String level) {
        return switch (level) {
            case "Excellent" -> "Outstanding performance. Keep up the excellent work.";
            case "Good" -> "Strong results. A little more focus can push you higher.";
            case "Average" -> "Satisfactory progress. Review weaker subjects regularly.";
            default -> "Additional practice recommended. Focus on low-scoring subjects.";
        };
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

    @SuppressWarnings("serial")
    static class AnimatedBar extends JPanel {
        private int value;
        private Color barColor;
        private Color trackColor;

        AnimatedBar(Color barColor, Color trackColor) {
            this.barColor = barColor;
            this.trackColor = trackColor;
            setOpaque(false);
            setPreferredSize(new Dimension(100, 14));
        }

        void setValue(int value) {
            this.value = Math.max(0, Math.min(100, value));
            repaint();
        }

        int getValue() { return value; }
        void setBarColor(Color c) { this.barColor = c; }
        void setTrackColor(Color c) { this.trackColor = c; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = 10;
            int y = (getHeight() - h) / 2;
            g2.setColor(trackColor);
            g2.fillRoundRect(0, y, getWidth(), h, h, h);
            int w = (int) Math.round(getWidth() * (value / 100.0));
            if (w > 0) {
                g2.setColor(barColor);
                g2.fillRoundRect(0, y, Math.max(w, h), h, h, h);
            }
            g2.dispose();
        }
    }
}
