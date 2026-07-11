package ui;

import model.Student;
import service.StudentService;
import util.Constants;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main dashboard body: form | table+details | analytics.
 */
public class DashboardPanel extends JPanel {

    private final AppTheme theme;
    private final StudentService service;
    private final StudentFormPanel formPanel;
    private final StudentTablePanel tablePanel;
    private final StatisticsPanel statisticsPanel;
    private final AnalyticsPanel analyticsPanel;

    private String searchQuery = "";
    private String gradeFilter = "All Grades";
    private String statusFilter = "All Status";

    public DashboardPanel(AppTheme theme, StudentService service) {
        this.theme = theme;
        this.service = service;
        setOpaque(false);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 8, 12));

        formPanel = new StudentFormPanel(theme);
        tablePanel = new StudentTablePanel(theme);
        statisticsPanel = new StatisticsPanel(theme);
        analyticsPanel = new AnalyticsPanel(theme);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(tablePanel, BorderLayout.CENTER);
        center.add(statisticsPanel, BorderLayout.SOUTH);

        add(formPanel, BorderLayout.WEST);
        add(center, BorderLayout.CENTER);
        add(analyticsPanel, BorderLayout.EAST);

        tablePanel.setSelectionListener(student -> {
            formPanel.loadStudent(student);
            statisticsPanel.showStudent(student);
        });
    }

    public StudentFormPanel getFormPanel() {
        return formPanel;
    }

    public void setFilters(String query, String grade, String status) {
        this.searchQuery = query == null ? "" : query;
        this.gradeFilter = grade == null ? "All Grades" : grade;
        this.statusFilter = status == null ? "All Status" : status;
    }

    public void resetFilters() {
        searchQuery = "";
        gradeFilter = "All Grades";
        statusFilter = "All Status";
        formPanel.clearForm();
        tablePanel.clearSelection();
        statisticsPanel.clear();
    }

    public void refresh() throws Exception {
        List<Student> rows = service.search(searchQuery, gradeFilter, statusFilter);
        int total = service.getStudentCount();
        tablePanel.setStudents(rows, total);

        Map<String, Integer> dist = emptyGradeMap();
        if (total > 0) {
            dist.putAll(service.getGradeDistribution());
        }
        Map<String, Double> subjectAvg = total == 0
            ? Map.of() : new LinkedHashMap<>(service.getSubjectAverages());
        List<Student> top = total == 0 ? Collections.emptyList() : service.getTopPerformers(3);
        List<Student> bottom = total == 0 ? Collections.emptyList() : service.getBottomPerformers(3);

        analyticsPanel.updateStats(
            total,
            total == 0 ? 0 : service.getClassAverage(),
            service.getHighestScorer(),
            service.getLowestScorer(),
            dist,
            subjectAvg,
            top,
            bottom,
            service.buildPerformanceSummary()
        );
        applyTheme();
    }

    public void applyTheme() {
        formPanel.applyTheme();
        tablePanel.applyTheme();
        statisticsPanel.applyTheme();
        analyticsPanel.applyTheme();
    }

    public void clearDetails() {
        statisticsPanel.clear();
    }

    private static Map<String, Integer> emptyGradeMap() {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        for (String g : Constants.GRADE_ORDER) {
            map.put(g, 0);
        }
        return map;
    }
}
