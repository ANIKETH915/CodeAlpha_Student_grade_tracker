package ui;

import model.Student;
import model.Subject;
import service.StudentService;
import util.Constants;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Main dashboard body with resizable splits (form | records+details | analytics).
 */
@SuppressWarnings({"serial", "this-escape"})
public class DashboardPanel extends JPanel {

    private final AppTheme theme;
    private final StudentService service;
    private final StudentFormPanel formPanel;
    private final StudentTablePanel tablePanel;
    private final StatisticsPanel statisticsPanel;
    private final AnalyticsPanel analyticsPanel;
    private final JSplitPane mainSplit;
    private final JSplitPane centerSplit;
    private final JSplitPane rightSplit;

    private String searchQuery = "";
    private String gradeFilter = "All Grades";
    private String statusFilter = "All Status";
    private Consumer<Student> externalSelectionHook;

    public DashboardPanel(AppTheme theme, StudentService service) {
        this.theme = theme;
        this.service = service;
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 12, 8, 12));

        formPanel = new StudentFormPanel(theme);
        tablePanel = new StudentTablePanel(theme);
        statisticsPanel = new StatisticsPanel(theme);
        analyticsPanel = new AnalyticsPanel(theme);

        centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tablePanel, statisticsPanel);
        centerSplit.setResizeWeight(0.50);
        centerSplit.setContinuousLayout(true);
        centerSplit.setOneTouchExpandable(false);
        centerSplit.setBorder(null);
        centerSplit.setDividerSize(8);

        rightSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, centerSplit, analyticsPanel);
        rightSplit.setResizeWeight(0.78);
        rightSplit.setContinuousLayout(true);
        rightSplit.setBorder(null);
        rightSplit.setDividerSize(8);

        mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formPanel, rightSplit);
        mainSplit.setResizeWeight(0.22);
        mainSplit.setContinuousLayout(true);
        mainSplit.setBorder(null);
        mainSplit.setDividerSize(8);

        styleSplit(mainSplit);
        styleSplit(rightSplit);
        styleSplit(centerSplit);

        add(mainSplit, BorderLayout.CENTER);

        tablePanel.setSelectionListener(this::loadStudentEverywhere);
    }

    public StudentFormPanel getFormPanel() {
        return formPanel;
    }

    public StudentTablePanel getTablePanel() {
        return tablePanel;
    }

    public void setRowActionListener(StudentTablePanel.RowActionListener listener) {
        tablePanel.setRowActionListener(listener);
    }

    public void setExternalSelectionHook(Consumer<Student> hook) {
        this.externalSelectionHook = hook;
    }

    public void applySubjects(List<Subject> subjects) {
        formPanel.setSubjects(subjects);
        statisticsPanel.setSubjects(subjects);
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
        Map<String, Double> subjectAvg = new LinkedHashMap<>(service.getSubjectAverages());

        analyticsPanel.updateStats(
            total,
            total == 0 ? 0 : service.getClassAverage(),
            service.getHighestScorer(),
            service.getLowestScorer(),
            dist,
            subjectAvg
        );
    }

    public void applyTheme() {
        setBackground(theme.background);
        styleSplit(mainSplit);
        styleSplit(rightSplit);
        styleSplit(centerSplit);
        formPanel.applyTheme();
        tablePanel.applyTheme();
        statisticsPanel.applyTheme();
        analyticsPanel.applyTheme();
    }

    public void clearDetails() {
        statisticsPanel.clear();
    }

    public void selectAndShow(Student student) {
        if (student == null) return;
        if (!tablePanel.selectStudentById(student.getStudentId())) {
            loadStudentEverywhere(student);
        }
    }

    private void loadStudentEverywhere(Student student) {
        if (student == null) return;
        formPanel.loadStudent(student);
        statisticsPanel.showStudent(student);
        if (externalSelectionHook != null) {
            externalSelectionHook.accept(student);
        }
    }

    private void styleSplit(JSplitPane split) {
        split.setBackground(theme.background);
        split.setOpaque(false);
        final Color dividerColor = theme.border;
        split.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override
                    public void setBorder(javax.swing.border.Border b) { }
                    @Override
                    public void paint(java.awt.Graphics g) {
                        g.setColor(theme.background);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        g.setColor(dividerColor);
                        if (orientation == JSplitPane.HORIZONTAL_SPLIT) {
                            int x = getWidth() / 2;
                            g.drawLine(x, 8, x, getHeight() - 8);
                        } else {
                            int y = getHeight() / 2;
                            g.drawLine(8, y, getWidth() - 8, y);
                        }
                    }
                };
            }
        });
    }

    private static Map<String, Integer> emptyGradeMap() {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        for (String g : Constants.GRADE_ORDER) {
            map.put(g, 0);
        }
        return map;
    }
}
