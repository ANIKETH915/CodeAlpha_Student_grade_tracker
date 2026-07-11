package ui;

import model.Student;
import util.Constants;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Right analytics dashboard: stats, doughnut chart, subject bars, summaries.
 */
public class AnalyticsPanel extends JPanel {

    private final AppTheme theme;
    private final JLabel totalStudents = new JLabel("0");
    private final JLabel classAverage = new JLabel("0.00%");
    private final JLabel highestScorer = new JLabel("—");
    private final JLabel lowestScorer = new JLabel("—");
    private final JLabel gradeCount = new JLabel(" ");
    private final JLabel topPerformers = new JLabel("<html>Top 3: —</html>");
    private final JLabel performance = new JLabel(" ");
    private final DoughnutChart doughnut = new DoughnutChart();
    private final SubjectChart subjectChart = new SubjectChart();

    public AnalyticsPanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(true);
        setPreferredSize(new Dimension(290, 0));
        setLayout(new BorderLayout(0, 10));
        putClientProperty("cardTitle", "Analytics");

        totalStudents.setFont(AppTheme.FONT_STAT);
        classAverage.setFont(AppTheme.FONT_STAT);
        highestScorer.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lowestScorer.setFont(new Font("Segoe UI", Font.BOLD, 13));

        JPanel stats = new JPanel(new GridLayout(4, 1, 0, 8));
        stats.setOpaque(false);
        stats.add(metric("TOTAL STUDENTS", totalStudents, theme.primary));
        stats.add(metric("CLASS AVERAGE", classAverage, theme.accent));
        stats.add(metric("HIGHEST SCORER", highestScorer, theme.success));
        stats.add(metric("LOWEST SCORER", lowestScorer, theme.warning));

        doughnut.setPreferredSize(new Dimension(0, 150));
        subjectChart.setPreferredSize(new Dimension(0, 120));

        gradeCount.setFont(AppTheme.FONT_SMALL);
        topPerformers.setFont(AppTheme.FONT_SMALL);
        performance.setFont(AppTheme.FONT_SMALL);

        JPanel gradeScale = new JPanel(new GridLayout(0, 1, 0, 2));
        gradeScale.setOpaque(false);
        gradeScale.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(theme.border, 1, true),
            "Grade Scale", 0, 0, AppTheme.FONT_BOLD_SMALL, theme.textMuted));
        for (String line : new String[]{
            "A+ ≥90   A ≥80   B+ ≥70",
            "B ≥60    C ≥50   D ≥40",
            "F <40    Pass ≥ 40%"
        }) {
            JLabel l = new JLabel(line);
            l.setFont(AppTheme.FONT_SMALL);
            gradeScale.add(l);
        }

        JPanel mid = new JPanel(new BorderLayout(0, 6));
        mid.setOpaque(false);
        mid.add(doughnut, BorderLayout.NORTH);
        mid.add(subjectChart, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        south.add(gradeCount, BorderLayout.NORTH);
        south.add(topPerformers, BorderLayout.CENTER);
        south.add(performance, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(stats, BorderLayout.NORTH);
        content.add(mid, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(south, BorderLayout.NORTH);
        bottom.add(gradeScale, BorderLayout.SOUTH);
        content.add(bottom, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        add(scroll, BorderLayout.CENTER);
    }

    public void updateStats(int count, double avg, Student high, Student low,
                            Map<String, Integer> dist, Map<String, Double> subjectAvg,
                            List<Student> top, List<Student> bottom, String summary) {
        totalStudents.setText(String.valueOf(count));
        classAverage.setText(String.format("%.2f%%", avg));
        if (high != null) {
            highestScorer.setText(String.format(
                "<html>%s<br/><span style='font-size:10px;'>%.1f%% (%s)</span></html>",
                high.getStudentName(), high.getPercentage(), high.getGrade()));
        } else {
            highestScorer.setText("—");
        }
        if (low != null) {
            lowestScorer.setText(String.format(
                "<html>%s<br/><span style='font-size:10px;'>%.1f%% (%s)</span></html>",
                low.getStudentName(), low.getPercentage(), low.getGrade()));
        } else {
            lowestScorer.setText("—");
        }

        StringBuilder gc = new StringBuilder("<html>Grade-wise: ");
        for (String g : Constants.GRADE_ORDER) {
            gc.append(g).append("=").append(dist.getOrDefault(g, 0)).append("  ");
        }
        gc.append("</html>");
        gradeCount.setText(gc.toString());

        StringBuilder tp = new StringBuilder("<html><b>Top 3:</b> ");
        for (int i = 0; i < top.size(); i++) {
            if (i > 0) tp.append(", ");
            tp.append(top.get(i).getStudentName());
        }
        tp.append("<br/><b>Bottom:</b> ");
        for (int i = 0; i < bottom.size(); i++) {
            if (i > 0) tp.append(", ");
            tp.append(bottom.get(i).getStudentName());
        }
        tp.append("</html>");
        topPerformers.setText(tp.toString());
        performance.setText(summary);

        doughnut.setData(dist);
        subjectChart.setData(subjectAvg);
        applyTheme();
    }

    public void applyTheme() {
        UiCards.styleCard(this, theme);
        totalStudents.setForeground(theme.text);
        classAverage.setForeground(theme.text);
        highestScorer.setForeground(theme.text);
        lowestScorer.setForeground(theme.text);
        gradeCount.setForeground(theme.textMuted);
        topPerformers.setForeground(theme.textMuted);
        performance.setForeground(theme.textMuted);
        doughnut.setTheme(theme);
        doughnut.setBackground(theme.card);
        subjectChart.setTheme(theme);
        subjectChart.setBackground(theme.card);
        doughnut.repaint();
        subjectChart.repaint();
    }

    private JPanel metric(String title, JLabel value, Color accent) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(theme.fieldBg);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent, 2, true),
            new EmptyBorder(8, 10, 8, 10)));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 10));
        t.setForeground(accent);
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    // ---- Java2D charts ----

    static class DoughnutChart extends JPanel {
        private Map<String, Integer> data = Map.of();
        private AppTheme theme;

        void setTheme(AppTheme theme) { this.theme = theme; }
        void setData(Map<String, Integer> data) { this.data = data; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int total = data.values().stream().mapToInt(Integer::intValue).sum();
            int size = Math.min(getWidth(), getHeight()) - 16;
            int x = (getWidth() - size) / 2;
            int y = 4;
            Color[] colors = theme != null ? theme.chartColors() : new Color[]{Color.BLUE};
            if (total == 0) {
                g2.setColor(theme != null ? theme.border : Color.LIGHT_GRAY);
                g2.setStroke(new BasicStroke(16f));
                g2.drawOval(x + 8, y + 8, size - 16, size - 16);
                g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
                g2.setFont(AppTheme.FONT_SMALL);
                String msg = "No data";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, y + size / 2);
                g2.dispose();
                return;
            }
            double start = 90;
            int i = 0;
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                if (e.getValue() > 0) {
                    double extent = e.getValue() * 360.0 / total;
                    g2.setColor(colors[i % colors.length]);
                    g2.fill(new Arc2D.Double(x, y, size, size, start, -extent, Arc2D.PIE));
                    start -= extent;
                }
                i++;
            }
            int hole = size / 2;
            g2.setColor(theme != null ? theme.card : Color.WHITE);
            g2.fillOval(x + hole / 2, y + hole / 2, hole, hole);
            g2.setColor(theme != null ? theme.text : Color.DARK_GRAY);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            String center = "Grades";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(center, (getWidth() - fm.stringWidth(center)) / 2, y + size / 2 + 4);
            g2.dispose();
        }
    }

    static class SubjectChart extends JPanel {
        private Map<String, Double> data = new LinkedHashMap<>();
        private AppTheme theme;

        void setTheme(AppTheme theme) { this.theme = theme; }
        void setData(Map<String, Double> data) {
            this.data = data != null ? data : Map.of();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(AppTheme.FONT_SMALL);
            g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
            g2.drawString("Subject Performance (avg %)", 4, 12);

            if (data.isEmpty()) {
                g2.dispose();
                return;
            }
            int y = 22;
            int barMax = getWidth() - 100;
            Color[] colors = theme != null ? theme.chartColors() : new Color[]{Color.BLUE};
            int i = 0;
            for (Map.Entry<String, Double> e : data.entrySet()) {
                String name = e.getKey().length() > 8 ? e.getKey().substring(0, 8) : e.getKey();
                g2.setColor(theme != null ? theme.text : Color.DARK_GRAY);
                g2.drawString(name, 4, y + 12);
                int w = (int) Math.round((e.getValue() / 100.0) * barMax);
                g2.setColor(colors[i % colors.length]);
                g2.fillRoundRect(70, y, Math.max(w, 2), 14, 8, 8);
                g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
                g2.drawString(String.format("%.0f", e.getValue()), 70 + Math.max(w, 2) + 6, y + 12);
                y += 20;
                i++;
            }
            g2.dispose();
        }
    }
}
