package ui;

import model.Student;
import util.Constants;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Right analytics — metric cards, grade donut, subject bars.
 */
@SuppressWarnings({"serial", "this-escape"})
public class AnalyticsPanel extends JPanel {

    private final AppTheme theme;
    private final UiCards.ShadowCard card;
    private final JLabel titleLabel = new JLabel("Analytics");
    private final JLabel totalStudents = new JLabel("0");
    private final JLabel classAverage = new JLabel("0.00%");
    private final JLabel highestScorer = new JLabel("—");
    private final JLabel lowestScorer = new JLabel("—");
    private final DoughnutChart doughnut = new DoughnutChart();
    private final SubjectChart subjectChart = new SubjectChart();
    private JPanel statsGrid;
    private JLabel chartHeading;
    private JLabel subjectHeading;

    public AnalyticsPanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(false);
        setPreferredSize(new Dimension(280, 0));
        setMinimumSize(new Dimension(240, 120));
        setLayout(new BorderLayout());
        card = UiCards.createCard(theme);
        add(card, BorderLayout.CENTER);
        build();
    }

    public void updateStats(int count, double avg, Student high, Student low,
                            Map<String, Integer> dist, Map<String, Double> subjectAvg) {
        totalStudents.setText(String.valueOf(count));
        classAverage.setText(String.format("%.2f%%", avg));

        if (high != null) {
            highestScorer.setText(htmlName(high.getStudentName(),
                String.format("%.1f%% · %s", high.getPercentage(), high.getGrade())));
        } else {
            highestScorer.setText("—");
        }
        if (low != null) {
            lowestScorer.setText(htmlName(low.getStudentName(),
                String.format("%.1f%% · %s", low.getPercentage(), low.getGrade())));
        } else {
            lowestScorer.setText("—");
        }

        doughnut.setData(dist);
        subjectChart.setData(subjectAvg);
        refreshValueColors();
        if (statsGrid != null) {
            for (java.awt.Component c : statsGrid.getComponents()) {
                if (c instanceof JPanel p) {
                    p.setPreferredSize(new Dimension(0, 60));
                }
            }
            statsGrid.revalidate();
        }
        doughnut.repaint();
        subjectChart.repaint();
    }



    public void applyTheme() {
        UiCards.styleCard(card, theme);
        titleLabel.setForeground(theme.text);
        if (chartHeading != null) chartHeading.setForeground(theme.text);
        if (subjectHeading != null) subjectHeading.setForeground(theme.text);
        refreshValueColors();
        doughnut.setTheme(theme);
        subjectChart.setTheme(theme);
        if (statsGrid != null) {
            for (java.awt.Component c : statsGrid.getComponents()) {
                if (c instanceof JPanel p) UiCards.refreshMetricCard(p, theme);
            }
        }
        doughnut.repaint();
        subjectChart.repaint();
    }

    private void refreshValueColors() {
        for (JLabel l : new JLabel[]{
            totalStudents, classAverage, highestScorer, lowestScorer
        }) {
            l.setForeground(theme.text);
        }
    }

    private void build() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(4, 8, 8, 8));

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel icon = new JLabel("\uD83D\uDCCA");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
        titleLabel.setFont(AppTheme.FONT_SECTION);
        header.add(icon);
        header.add(titleLabel);
        content.add(header);
        content.add(Box.createVerticalStrut(10));

        // Flexible vertical stack — cards grow with content (no clipping)
        statsGrid = new JPanel();
        statsGrid.setOpaque(false);
        statsGrid.setLayout(new BoxLayout(statsGrid, BoxLayout.Y_AXIS));
        statsGrid.setAlignmentX(LEFT_ALIGNMENT);
        addMetric(statsGrid, "TOTAL STUDENTS", totalStudents, "primary");
        addMetric(statsGrid, "CLASS AVERAGE", classAverage, "success");
        addMetric(statsGrid, "HIGHEST SCORER", highestScorer, "warning");
        addMetric(statsGrid, "LOWEST SCORER", lowestScorer, "danger");
        content.add(statsGrid);
        content.add(Box.createVerticalStrut(12));

        chartHeading = new JLabel("Grade Distribution");
        chartHeading.setFont(AppTheme.FONT_BOLD_SMALL);
        chartHeading.setAlignmentX(CENTER_ALIGNMENT);
        content.add(chartHeading);
        content.add(Box.createVerticalStrut(4));

        doughnut.setPreferredSize(new Dimension(200, 180));
        doughnut.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        doughnut.setMinimumSize(new Dimension(120, 120));
        doughnut.setAlignmentX(CENTER_ALIGNMENT);
        content.add(doughnut);
        content.add(Box.createVerticalStrut(12));

        subjectHeading = new JLabel("Subject Performance");
        subjectHeading.setFont(AppTheme.FONT_BOLD_SMALL);
        subjectHeading.setAlignmentX(CENTER_ALIGNMENT);
        content.add(subjectHeading);
        content.add(Box.createVerticalStrut(4));

        subjectChart.setPreferredSize(new Dimension(200, 140));
        subjectChart.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        subjectChart.setMinimumSize(new Dimension(120, 100));
        subjectChart.setAlignmentX(CENTER_ALIGNMENT);
        content.add(subjectChart);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(scroll, BorderLayout.CENTER);
    }

    private void addMetric(JPanel parent, String title, JLabel value, String role) {
        JPanel card = UiCards.metricCard(title, value, role, theme);
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(0, 60));
        card.setMinimumSize(new Dimension(80, 60));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        parent.add(card);
        parent.add(Box.createVerticalStrut(4));
    }

    private static String htmlName(String name, String sub) {
        return "<html><body>"
            + escape(name)
            + "<br/><span style='font-size:10px;'>" + escape(sub) + "</span></body></html>";
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.format("%.0f", v) : String.format("%.2f", v);
    }

    @SuppressWarnings("serial")
    static class DoughnutChart extends JPanel {
        private Map<String, Integer> data = Map.of();
        private AppTheme theme;

        void setTheme(AppTheme theme) { this.theme = theme; }
        void setData(Map<String, Integer> data) { this.data = data != null ? data : Map.of(); repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int total = data.values().stream().mapToInt(Integer::intValue).sum();
            int size = Math.min(Math.min(getWidth(), getHeight()) - 8, 140);
            if (size < 40) {
                g2.dispose();
                return;
            }
            int x = (getWidth() - size) / 2;
            int y = 4;
            Color[] colors = theme != null ? theme.chartColors() : new Color[]{Color.BLUE};
            if (total == 0) {
                g2.setColor(theme != null ? theme.border : Color.LIGHT_GRAY);
                g2.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x + 8, y + 8, size - 16, size - 16);
                g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
                g2.setFont(AppTheme.FONT_SMALL);
                String msg = "No data";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, y + size / 2 + 4);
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
            int hole = (int) (size * 0.55);
            g2.setColor(theme != null ? theme.card : Color.WHITE);
            g2.fillOval(x + (size - hole) / 2, y + (size - hole) / 2, hole, hole);
            g2.setColor(theme != null ? theme.text : Color.DARK_GRAY);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            String center = total + "";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(center, (getWidth() - fm.stringWidth(center)) / 2, y + size / 2);
            g2.setFont(AppTheme.FONT_SMALL);
            g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
            String sub = "students";
            fm = g2.getFontMetrics();
            g2.drawString(sub, (getWidth() - fm.stringWidth(sub)) / 2, y + size / 2 + 14);
            g2.dispose();
        }
    }

    @SuppressWarnings("serial")
    static class SubjectChart extends JPanel {
        private Map<String, Double> data = new LinkedHashMap<>();
        private AppTheme theme;

        void setTheme(AppTheme theme) { this.theme = theme; }
        void setData(Map<String, Double> data) {
            this.data = data != null ? data : Map.of();
            int rows = Math.max(1, this.data.size());
            setPreferredSize(new Dimension(200, 8 + rows * 26));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(AppTheme.FONT_SMALL);
            if (data.isEmpty()) {
                g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
                g2.drawString("No subject data", 4, 20);
                g2.dispose();
                return;
            }
            int y = 4;
            int labelW = 78;
            int barMax = Math.max(40, getWidth() - labelW - 48);
            Color[] colors = theme != null ? theme.chartColors() : new Color[]{Color.BLUE};
            int i = 0;
            for (Map.Entry<String, Double> e : data.entrySet()) {
                String name = e.getKey();
                g2.setColor(theme != null ? theme.text : Color.DARK_GRAY);
                // Draw full name clipped only by available label width (no ellipsis truncation of data)
                FontMetrics fm = g2.getFontMetrics();
                String draw = name;
                while (fm.stringWidth(draw) > labelW - 4 && draw.length() > 3) {
                    draw = draw.substring(0, draw.length() - 1);
                }
                if (!draw.equals(name) && draw.length() > 2) {
                    draw = draw.substring(0, Math.max(1, draw.length() - 1)) + "…";
                }
                g2.drawString(draw, 2, y + 11);
                setToolTipText(buildTips());
                g2.setColor(theme != null ? theme.progressTrack : Color.LIGHT_GRAY);
                g2.fillRoundRect(labelW, y + 2, barMax, 10, 8, 8);
                int w = (int) Math.round((e.getValue() / 100.0) * barMax);
                g2.setColor(colors[i % colors.length]);
                g2.fillRoundRect(labelW, y + 2, Math.max(w, 2), 10, 8, 8);
                g2.setColor(theme != null ? theme.textMuted : Color.GRAY);
                g2.drawString(String.format("%.0f%%", e.getValue()), labelW + barMax + 4, y + 11);
                y += 26;
                i++;
            }
            g2.dispose();
        }

        private String buildTips() {
            StringBuilder sb = new StringBuilder("<html>");
            for (Map.Entry<String, Double> e : data.entrySet()) {
                sb.append(e.getKey()).append(": ")
                    .append(String.format("%.1f%%", e.getValue())).append("<br/>");
            }
            sb.append("</html>");
            return sb.toString();
        }
    }
}
