package ui;

import model.Student;
import service.GradeTrackerService;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.awt.print.PrinterException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Premium dashboard window for the Student Grade Tracker.
 */
public class GradeTrackerFrame extends JFrame {

    private static final String APP_VERSION = "v2.0.0";
    private static final String[] SUBJECT_ICONS = {"∑", "⚗", "✎", "🏛", "💻"};

    private final AppTheme theme = new AppTheme();
    private final GradeTrackerService service = new GradeTrackerService();
    private final StudentTableModel tableModel = new StudentTableModel();

    private JPanel root;
    private JPanel headerPanel;
    private JPanel footerPanel;
    private JPanel formCard;
    private JPanel tableCard;
    private JPanel detailsCard;
    private JPanel analyticsCard;

    private JTextField idField;
    private JTextField nameField;
    private JTextField[] markFields;
    private JTextField searchField;
    private JTable studentTable;
    private JComboBox<String> sortCombo;
    private JComboBox<String> gradeFilterCombo;
    private JComboBox<String> statusFilterCombo;

    private JLabel totalStudentsLabel;
    private JLabel classAverageLabel;
    private JLabel highestScorerLabel;
    private JLabel lowestScorerLabel;
    private JLabel headerClockLabel;
    private JLabel footerClockLabel;
    private JLabel footerDateLabel;
    private JLabel recordCountLabel;
    private JLabel performanceSummaryLabel;
    private JLabel topPerformersLabel;
    private JLabel gradeCountLabel;

    private JLabel avatarLabel;
    private JLabel detailNameLabel;
    private JLabel detailIdLabel;
    private JLabel gradeBadgeLabel;
    private JLabel statusBadgeLabel;
    private JLabel detailTotalLabel;
    private JLabel detailAvgLabel;
    private JLabel detailPctLabel;
    private JLabel detailHighLabel;
    private JLabel detailLowLabel;
    private JProgressBar[] subjectBars;
    private JLabel[] subjectBarLabels;

    private DoughnutChartPanel chartPanel;
    private RoundedButton darkModeBtn;
    private final java.util.List<RoundedButton> themedButtons = new java.util.ArrayList<>();
    private final java.util.List<JTextField> themedFields = new java.util.ArrayList<>();

    private String selectedStudentId;

    public GradeTrackerFrame() {
        setTitle("Student Grade Tracker  |  CodeAlpha Internship  |  " + APP_VERSION);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1360, 800));
        setLocationRelativeTo(null);
        setIconImage(createAppIcon());

        tableModel.setRankSource(service);

        root = new JPanel(new BorderLayout(0, 0));
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        applyTheme();
        bindShortcuts();
        refreshAll();
        startClock();
        clearStudentDetails();
    }

    // =========================================================================
    // Layout
    // =========================================================================

    private JPanel buildHeader() {
        headerPanel = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new java.awt.GradientPaint(
                    0, 0, theme.primaryDark, getWidth(), 0, theme.headerGradientEnd));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        headerPanel.setBorder(new EmptyBorder(12, 18, 12, 18));
        headerPanel.setPreferredSize(new Dimension(0, 78));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        brand.setOpaque(false);

        JLabel logo = new JLabel("SGT") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        logo.setForeground(new Color(25, 118, 210));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setPreferredSize(new Dimension(46, 46));
        logo.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel title = new JLabel("Student Grade Tracker");
        title.setFont(AppTheme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("CodeAlpha Java Programming Internship  •  Task 1");
        subtitle.setFont(AppTheme.FONT_SUBTITLE);
        subtitle.setForeground(new Color(220, 230, 255));
        titles.add(title);
        titles.add(subtitle);
        brand.add(logo);
        brand.add(titles);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        actions.setOpaque(false);

        searchField = createRoundedField(16);
        searchField.setPreferredSize(new Dimension(200, 34));
        searchField.setToolTipText("Search by Student ID or Name (live)");
        searchField.getDocument().addDocumentListener(simpleDocListener(this::applyFilters));

        gradeFilterCombo = new JComboBox<>(new String[]{
            "All Grades", "A+", "A", "B+", "B", "C", "D", "F"
        });
        statusFilterCombo = new JComboBox<>(new String[]{"All Status", "Pass", "Fail"});
        styleCombo(gradeFilterCombo);
        styleCombo(statusFilterCombo);
        gradeFilterCombo.setToolTipText("Filter by grade");
        statusFilterCombo.setToolTipText("Filter by Pass/Fail");
        gradeFilterCombo.addActionListener(e -> applyFilters());
        statusFilterCombo.addActionListener(e -> applyFilters());

        RoundedButton refreshBtn = makeBtn("Refresh", new Color(255, 255, 255, 40), Color.WHITE, "header");
        refreshBtn.setToolTipText("Refresh table and statistics (F5)");
        refreshBtn.addActionListener(e -> refreshAll());

        darkModeBtn = makeBtn("Dark", new Color(255, 255, 255, 40), Color.WHITE, "header");
        darkModeBtn.setToolTipText("Toggle Dark / Light mode");
        darkModeBtn.addActionListener(e -> {
            theme.toggle();
            darkModeBtn.setText(theme.isDark() ? "Light" : "Dark");
            applyTheme();
        });

        headerClockLabel = new JLabel();
        headerClockLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        headerClockLabel.setForeground(Color.WHITE);

        actions.add(searchField);
        actions.add(gradeFilterCombo);
        actions.add(statusFilterCombo);
        actions.add(refreshBtn);
        actions.add(darkModeBtn);
        actions.add(headerClockLabel);

        headerPanel.add(brand, BorderLayout.WEST);
        headerPanel.add(actions, BorderLayout.EAST);
        return headerPanel;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(12, 12));
        body.setBorder(new EmptyBorder(12, 12, 8, 12));
        body.setOpaque(false);

        body.add(buildFormPanel(), BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(buildTablePanel(), BorderLayout.CENTER);
        center.add(buildDetailsPanel(), BorderLayout.SOUTH);
        body.add(center, BorderLayout.CENTER);

        body.add(buildAnalyticsPanel(), BorderLayout.EAST);
        return body;
    }

    private JPanel buildFormPanel() {
        formCard = createCard("Student Form");
        formCard.setPreferredSize(new Dimension(310, 0));
        formCard.setLayout(new BorderLayout(0, 8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 2, 3, 2);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.gridx = 0;

        idField = createRoundedField(14);
        nameField = createRoundedField(14);
        markFields = new JTextField[Student.SUBJECTS.length];
        idField.setToolTipText("Unique Student ID");
        nameField.setToolTipText("Full name of the student");

        int row = 0;
        gbc.gridy = row++;
        form.add(label("🆔  Student ID *"), gbc);
        gbc.gridy = row++;
        form.add(idField, gbc);
        gbc.gridy = row++;
        form.add(label("👤  Full Name *"), gbc);
        gbc.gridy = row++;
        form.add(nameField, gbc);

        for (int i = 0; i < Student.SUBJECTS.length; i++) {
            markFields[i] = createRoundedField(14);
            markFields[i].setToolTipText(Student.SUBJECTS[i] + " marks (0–100)");
            gbc.gridy = row++;
            form.add(label(SUBJECT_ICONS[i] + "  " + Student.SUBJECTS[i] + " *"), gbc);
            gbc.gridy = row++;
            form.add(markFields[i], gbc);
        }

        JPanel buttons = new JPanel(new GridLayout(0, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(6, 0, 0, 0));

        RoundedButton addBtn = makeBtn("Add", theme.success, Color.WHITE, "success");
        RoundedButton updateBtn = makeBtn("Update", theme.accent, Color.WHITE, "accent");
        RoundedButton deleteBtn = makeBtn("Delete", theme.danger, Color.WHITE, "danger");
        RoundedButton clearBtn = makeBtn("Clear", new Color(96, 125, 139), Color.WHITE, "muted");
        RoundedButton sortBtn = makeBtn("Sort", theme.warning, Color.WHITE, "warning");
        RoundedButton saveBtn = makeBtn("Save", theme.purple, Color.WHITE, "purple");
        RoundedButton loadBtn = makeBtn("Load", theme.primary, Color.WHITE, "primary");
        RoundedButton exportBtn = makeBtn("Export", new Color(0, 151, 167), Color.WHITE, "teal");
        RoundedButton importBtn = makeBtn("Import", new Color(0, 121, 107), Color.WHITE, "teal2");
        RoundedButton backupBtn = makeBtn("Backup", new Color(69, 90, 100), Color.WHITE, "muted");
        RoundedButton printBtn = makeBtn("Print", new Color(81, 45, 168), Color.WHITE, "purple");
        RoundedButton exitBtn = makeBtn("Exit", theme.primaryDark, Color.WHITE, "primaryDark");

        sortCombo = new JComboBox<>(new String[]{
            "Name", "Percentage", "Average", "Highest Marks", "Lowest Marks"
        });
        styleCombo(sortCombo);
        sortCombo.setToolTipText("Sort students by selected field");

        addBtn.setToolTipText("Add new student (Ctrl+N then fill form)");
        updateBtn.setToolTipText("Update selected student");
        deleteBtn.setToolTipText("Delete selected student (Del)");
        clearBtn.setToolTipText("Clear form fields");
        sortBtn.setToolTipText("Apply sort");
        saveBtn.setToolTipText("Save data to CSV (Ctrl+S)");
        loadBtn.setToolTipText("Load data from CSV (Ctrl+O)");
        exportBtn.setToolTipText("Export all students to CSV (Ctrl+E)");
        importBtn.setToolTipText("Import students from CSV");
        backupBtn.setToolTipText("Create backup copy of data");
        printBtn.setToolTipText("Print report card for selected student (Ctrl+P)");
        exitBtn.setToolTipText("Exit application");

        addBtn.addActionListener(e -> addStudent());
        updateBtn.addActionListener(e -> updateStudent());
        deleteBtn.addActionListener(e -> deleteStudent());
        clearBtn.addActionListener(e -> clearForm());
        sortBtn.addActionListener(e -> sortStudents());
        saveBtn.addActionListener(e -> saveData());
        loadBtn.addActionListener(e -> loadData(true));
        exportBtn.addActionListener(e -> exportCsv());
        importBtn.addActionListener(e -> importCsv());
        backupBtn.addActionListener(e -> backupData());
        printBtn.addActionListener(e -> printReportCard());
        exitBtn.addActionListener(e -> exitApplication());

        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);
        buttons.add(sortCombo);
        buttons.add(sortBtn);
        buttons.add(saveBtn);
        buttons.add(loadBtn);
        buttons.add(exportBtn);
        buttons.add(importBtn);
        buttons.add(backupBtn);
        buttons.add(printBtn);
        buttons.add(exitBtn);

        JPanel wrap = new JPanel(new BorderLayout(0, 8));
        wrap.setOpaque(false);
        wrap.add(form, BorderLayout.NORTH);
        wrap.add(buttons, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(wrap);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        formCard.add(scroll, BorderLayout.CENTER);
        return formCard;
    }

    private JPanel buildTablePanel() {
        tableCard = createCard("Student Records");
        tableCard.setLayout(new BorderLayout(0, 8));

        studentTable = new JTable(tableModel);
        studentTable.setRowHeight(32);
        studentTable.setFont(AppTheme.FONT_BODY);
        studentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        studentTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        studentTable.setShowGrid(false);
        studentTable.setIntercellSpacing(new Dimension(0, 0));
        studentTable.setFillsViewportHeight(true);

        int[] widths = {50, 70, 120, 55, 60, 60, 60, 65, 55, 55, 60, 50, 50, 55, 55};
        for (int i = 0; i < widths.length && i < studentTable.getColumnCount(); i++) {
            studentTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        studentTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    c.setBackground(theme.selection);
                } else {
                    c.setBackground(row % 2 == 0 ? theme.card : theme.tableAlt);
                }
                setHorizontalAlignment(column <= 2 ? LEFT : CENTER);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                setFont(AppTheme.FONT_BODY);
                setForeground(theme.text);
                if (column == 14 && value != null) {
                    if ("Pass".equals(value.toString())) {
                        setForeground(theme.success);
                        setFont(AppTheme.FONT_BOLD_SMALL);
                    } else if ("Fail".equals(value.toString())) {
                        setForeground(theme.danger);
                        setFont(AppTheme.FONT_BOLD_SMALL);
                    }
                }
                if (column == 13) {
                    setForeground(theme.purple);
                    setFont(AppTheme.FONT_BOLD_SMALL);
                }
                if (column == 0) {
                    setForeground(theme.primary);
                    setFont(AppTheme.FONT_BOLD_SMALL);
                }
                return c;
            }
        });

        studentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = studentTable.getSelectedRow();
                if (row >= 0) {
                    Student s = tableModel.getStudentAt(row);
                    loadStudentIntoForm(s);
                    showStudentDetails(s);
                }
            }
        });

        JScrollPane scroll = new JScrollPane(studentTable);
        scroll.setBorder(BorderFactory.createLineBorder(theme.border));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        recordCountLabel = new JLabel("0 students");
        recordCountLabel.setFont(AppTheme.FONT_SMALL);
        JLabel tip = new JLabel("Select a row to view details  •  Ctrl+S Save  •  F5 Refresh");
        tip.setFont(AppTheme.FONT_SMALL);
        tip.setForeground(theme.textMuted);
        tip.setHorizontalAlignment(SwingConstants.RIGHT);
        bottom.add(recordCountLabel, BorderLayout.WEST);
        bottom.add(tip, BorderLayout.EAST);

        tableCard.add(scroll, BorderLayout.CENTER);
        tableCard.add(bottom, BorderLayout.SOUTH);
        return tableCard;
    }

    private JPanel buildDetailsPanel() {
        detailsCard = createCard("Student Details");
        detailsCard.setPreferredSize(new Dimension(0, 220));
        detailsCard.setLayout(new BorderLayout(16, 8));

        JPanel identity = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        identity.setOpaque(false);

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
        avatarLabel.setOpaque(false);

        detailNameLabel = new JLabel("Select a student");
        detailNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        detailIdLabel = new JLabel("ID: —");
        detailIdLabel.setFont(AppTheme.FONT_SMALL);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        gradeBadgeLabel = badge("—", theme.purple);
        statusBadgeLabel = badge("—", theme.success);
        badges.add(gradeBadgeLabel);
        badges.add(statusBadgeLabel);

        JPanel idBlock = new JPanel(new GridLayout(3, 1, 0, 2));
        idBlock.setOpaque(false);
        idBlock.add(detailNameLabel);
        idBlock.add(detailIdLabel);
        idBlock.add(badges);

        identity.add(avatarLabel);
        identity.add(idBlock);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        top.add(identity, BorderLayout.WEST);
        top.add(buildMiniStatRow(), BorderLayout.CENTER);

        JPanel bars = new JPanel(new GridLayout(Student.SUBJECTS.length, 1, 0, 3));
        bars.setOpaque(false);
        subjectBars = new JProgressBar[Student.SUBJECTS.length];
        subjectBarLabels = new JLabel[Student.SUBJECTS.length];
        for (int i = 0; i < Student.SUBJECTS.length; i++) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            subjectBarLabels[i] = new JLabel(Student.SUBJECTS[i]);
            subjectBarLabels[i].setFont(AppTheme.FONT_BOLD_SMALL);
            subjectBarLabels[i].setPreferredSize(new Dimension(90, 18));
            subjectBars[i] = new JProgressBar(0, 100);
            subjectBars[i].setStringPainted(true);
            subjectBars[i].setFont(AppTheme.FONT_SMALL);
            subjectBars[i].setBorderPainted(false);
            subjectBars[i].setBackground(theme.fieldBg);
            row.add(subjectBarLabels[i], BorderLayout.WEST);
            row.add(subjectBars[i], BorderLayout.CENTER);
            bars.add(row);
        }

        detailsCard.add(top, BorderLayout.NORTH);
        detailsCard.add(bars, BorderLayout.CENTER);
        return detailsCard;
    }

    private JPanel buildMiniStatRow() {
        JPanel row = new JPanel(new GridLayout(1, 5, 6, 0));
        row.setOpaque(false);
        detailTotalLabel = new JLabel("—", SwingConstants.CENTER);
        detailAvgLabel = new JLabel("—", SwingConstants.CENTER);
        detailPctLabel = new JLabel("—", SwingConstants.CENTER);
        detailHighLabel = new JLabel("—", SwingConstants.CENTER);
        detailLowLabel = new JLabel("—", SwingConstants.CENTER);
        row.add(wrapChip("TOTAL", detailTotalLabel, theme.primary));
        row.add(wrapChip("AVERAGE", detailAvgLabel, theme.accent));
        row.add(wrapChip("PERCENT", detailPctLabel, theme.purple));
        row.add(wrapChip("HIGHEST", detailHighLabel, theme.success));
        row.add(wrapChip("LOWEST", detailLowLabel, theme.warning));
        return row;
    }

    private JPanel wrapChip(String title, JLabel value, Color accent) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(theme.fieldBg);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
            new EmptyBorder(4, 6, 4, 6)
        ));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 9));
        t.setForeground(accent);
        value.setFont(new Font("Segoe UI", Font.BOLD, 13));
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildAnalyticsPanel() {
        analyticsCard = createCard("Analytics");
        analyticsCard.setPreferredSize(new Dimension(280, 0));
        analyticsCard.setLayout(new BorderLayout(0, 10));

        JPanel stats = new JPanel(new GridLayout(4, 1, 0, 8));
        stats.setOpaque(false);
        totalStudentsLabel = new JLabel("0");
        classAverageLabel = new JLabel("0.00%");
        highestScorerLabel = new JLabel("—");
        lowestScorerLabel = new JLabel("—");
        totalStudentsLabel.setFont(AppTheme.FONT_STAT);
        classAverageLabel.setFont(AppTheme.FONT_STAT);
        highestScorerLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lowestScorerLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));

        stats.add(metricCard("TOTAL STUDENTS", totalStudentsLabel, theme.primary));
        stats.add(metricCard("CLASS AVERAGE", classAverageLabel, theme.accent));
        stats.add(metricCard("HIGHEST SCORER", highestScorerLabel, theme.success));
        stats.add(metricCard("LOWEST SCORER", lowestScorerLabel, theme.warning));

        chartPanel = new DoughnutChartPanel();
        chartPanel.setPreferredSize(new Dimension(0, 160));

        gradeCountLabel = new JLabel(" ");
        gradeCountLabel.setFont(AppTheme.FONT_SMALL);

        topPerformersLabel = new JLabel("<html>Top 3: —</html>");
        topPerformersLabel.setFont(AppTheme.FONT_SMALL);

        performanceSummaryLabel = new JLabel(" ");
        performanceSummaryLabel.setFont(AppTheme.FONT_SMALL);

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

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        south.add(gradeCountLabel, BorderLayout.NORTH);
        south.add(topPerformersLabel, BorderLayout.CENTER);
        south.add(performanceSummaryLabel, BorderLayout.SOUTH);

        JPanel mid = new JPanel(new BorderLayout(0, 6));
        mid.setOpaque(false);
        mid.add(chartPanel, BorderLayout.CENTER);
        mid.add(south, BorderLayout.SOUTH);

        JScrollPane analyticsScroll = new JScrollPane();
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(stats, BorderLayout.NORTH);
        content.add(mid, BorderLayout.CENTER);
        content.add(gradeScale, BorderLayout.SOUTH);
        analyticsScroll.setViewportView(content);
        analyticsScroll.setBorder(null);
        analyticsScroll.setOpaque(false);
        analyticsScroll.getViewport().setOpaque(false);

        analyticsCard.add(analyticsScroll, BorderLayout.CENTER);
        return analyticsCard;
    }

    private JPanel buildFooter() {
        footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBorder(new EmptyBorder(8, 18, 8, 18));

        JLabel left = new JLabel(APP_VERSION + "  •  Built with Java Swing  •  CodeAlpha Internship");
        left.setFont(AppTheme.FONT_SMALL);
        left.setForeground(new Color(200, 210, 230));

        footerDateLabel = new JLabel();
        footerClockLabel = new JLabel();
        footerDateLabel.setFont(AppTheme.FONT_BOLD_SMALL);
        footerClockLabel.setFont(AppTheme.FONT_BOLD_SMALL);
        footerDateLabel.setForeground(Color.WHITE);
        footerClockLabel.setForeground(Color.WHITE);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        right.setOpaque(false);
        right.add(footerDateLabel);
        right.add(footerClockLabel);

        footerPanel.add(left, BorderLayout.WEST);
        footerPanel.add(right, BorderLayout.EAST);
        return footerPanel;
    }

    // =========================================================================
    // Theme / helpers
    // =========================================================================

    private void applyTheme() {
        root.setBackground(theme.background);
        if (headerPanel != null) {
            headerPanel.repaint();
        }
        if (footerPanel != null) {
            footerPanel.setBackground(theme.primaryDark);
        }
        restyleCardTitle(formCard);
        restyleCardTitle(tableCard);
        restyleCardTitle(detailsCard);
        restyleCardTitle(analyticsCard);

        for (JTextField f : themedFields) {
            f.setBackground(theme.fieldBg);
            f.setForeground(theme.text);
            f.setCaretColor(theme.text);
            f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border, 1, true),
                new EmptyBorder(6, 10, 6, 10)
            ));
        }

        // Refresh action button palette for current theme
        for (RoundedButton btn : themedButtons) {
            Object role = btn.getClientProperty("role");
            if (role == null) {
                continue;
            }
            switch (role.toString()) {
                case "success" -> btn.setColors(theme.success);
                case "accent" -> btn.setColors(theme.accent);
                case "danger" -> btn.setColors(theme.danger);
                case "warning" -> btn.setColors(theme.warning);
                case "purple" -> btn.setColors(theme.purple);
                case "primary" -> btn.setColors(theme.primary);
                case "primaryDark" -> btn.setColors(theme.primaryDark);
                case "header" -> btn.setColors(new Color(255, 255, 255, 50));
                default -> { }
            }
        }

        if (studentTable != null) {
            studentTable.setBackground(theme.card);
            studentTable.setForeground(theme.text);
            studentTable.setSelectionBackground(theme.selection);
            studentTable.setSelectionForeground(theme.text);
            JTableHeader th = studentTable.getTableHeader();
            th.setBackground(theme.primary);
            th.setForeground(Color.WHITE);
            th.setFont(AppTheme.FONT_BOLD_SMALL);
            th.setOpaque(true);
            th.setPreferredSize(new Dimension(0, 36));
            studentTable.repaint();
        }

        if (subjectBars != null) {
            Color[] barColors = {
                theme.primary, theme.success, theme.purple, theme.warning, theme.accent
            };
            for (int i = 0; i < subjectBars.length; i++) {
                subjectBars[i].setForeground(barColors[i]);
                subjectBars[i].setBackground(theme.fieldBg);
                subjectBarLabels[i].setForeground(theme.textMuted);
            }
        }

        if (chartPanel != null) {
            chartPanel.setTheme(theme);
            chartPanel.setOpaque(true);
            chartPanel.setBackground(theme.card);
            chartPanel.repaint();
        }

        if (recordCountLabel != null) {
            recordCountLabel.setForeground(theme.textMuted);
        }
        if (detailNameLabel != null) {
            detailNameLabel.setForeground(theme.text);
            detailIdLabel.setForeground(theme.textMuted);
        }
        refreshStatistics();
        repaint();
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel();
        card.setBackground(theme.card);
        card.putClientProperty("cardTitle", title);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(theme.border, 1, true),
            BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                    BorderFactory.createEmptyBorder(),
                    title, 0, 0, AppTheme.FONT_SECTION, theme.primary),
                new EmptyBorder(8, 12, 12, 12)
            )
        ));
        return card;
    }

    private void restyleCardTitle(JPanel card) {
        if (card == null) {
            return;
        }
        String title = String.valueOf(card.getClientProperty("cardTitle"));
        if ("null".equals(title)) {
            title = "";
        }
        card.setBackground(theme.card);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(theme.border, 1, true),
            BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                    BorderFactory.createEmptyBorder(),
                    title, 0, 0, AppTheme.FONT_SECTION, theme.primary),
                new EmptyBorder(8, 12, 12, 12)
            )
        ));
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_BOLD_SMALL);
        l.setForeground(theme.textMuted);
        return l;
    }

    private JTextField createRoundedField(int cols) {
        JTextField field = new JTextField(cols);
        field.setFont(AppTheme.FONT_BODY);
        field.setPreferredSize(new Dimension(100, 32));
        field.setBackground(theme.fieldBg);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(theme.border, 1, true),
            new EmptyBorder(6, 10, 6, 10)
        ));
        themedFields.add(field);
        return field;
    }

    private RoundedButton makeBtn(String text, Color bg, Color fg, String role) {
        RoundedButton btn = new RoundedButton(text, bg, fg);
        btn.putClientProperty("role", role);
        themedButtons.add(btn);
        return btn;
    }

    private void styleCombo(JComboBox<String> combo) {
        combo.setFont(AppTheme.FONT_SMALL);
        combo.setPreferredSize(new Dimension(120, 32));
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

    private JPanel metricCard(String title, JLabel value, Color accent) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(theme.fieldBg);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent, 2, true),
            new EmptyBorder(8, 10, 8, 10)
        ));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 10));
        t.setForeground(accent);
        value.setForeground(theme.text);
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        p.putClientProperty("accent", accent);
        return p;
    }

    private DocumentListener simpleDocListener(Runnable action) {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        };
    }

    private void startClock() {
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");
        DateTimeFormatter fullFmt = DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm:ss");
        Timer timer = new Timer(1000, e -> {
            LocalDateTime now = LocalDateTime.now();
            headerClockLabel.setText(now.format(fullFmt));
            footerDateLabel.setText(now.format(dateFmt));
            footerClockLabel.setText(now.format(timeFmt));
        });
        timer.setInitialDelay(0);
        timer.start();
    }

    private void bindShortcuts() {
        JComponent rootPane = getRootPane();
        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK), "save");
        rootPane.getActionMap().put("save", action(e -> saveData()));

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_O, KeyEvent.CTRL_DOWN_MASK), "load");
        rootPane.getActionMap().put("load", action(e -> loadData(true)));

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.CTRL_DOWN_MASK), "export");
        rootPane.getActionMap().put("export", action(e -> exportCsv()));

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_P, KeyEvent.CTRL_DOWN_MASK), "print");
        rootPane.getActionMap().put("print", action(e -> printReportCard()));

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK), "find");
        rootPane.getActionMap().put("find", action(e -> searchField.requestFocusInWindow()));

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refresh");
        rootPane.getActionMap().put("refresh", action(e -> refreshAll()));

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete");
        rootPane.getActionMap().put("delete", action(e -> deleteStudent()));
    }

    private AbstractAction action(java.util.function.Consumer<ActionEvent> consumer) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                consumer.accept(e);
            }
        };
    }

    private BufferedImage createAppIcon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(25, 118, 210));
        g2.fillRoundRect(0, 0, 64, 64, 16, 16);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        FontMetrics fm = g2.getFontMetrics();
        String text = "SGT";
        g2.drawString(text, (64 - fm.stringWidth(text)) / 2, (64 + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
        return img;
    }

    // =========================================================================
    // Actions
    // =========================================================================

    private void addStudent() {
        try {
            Student student = readStudentFromForm();
            service.addStudent(student);
            clearForm();
            refreshAll();
            showSuccess("Student \"" + student.getName() + "\" added successfully.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateStudent() {
        if (selectedStudentId == null) {
            showError("Please select a student from the table to update.");
            return;
        }
        try {
            Student student = readStudentFromForm();
            service.updateStudent(selectedStudentId, student);
            selectedStudentId = student.getStudentId();
            refreshAll();
            showStudentDetails(service.findById(selectedStudentId));
            showSuccess("Student \"" + student.getName() + "\" updated successfully.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteStudent() {
        if (selectedStudentId == null) {
            showError("Please select a student from the table to delete.");
            return;
        }
        Student existing = service.findById(selectedStudentId);
        if (existing == null) {
            showError("Selected student no longer exists.");
            clearForm();
            refreshAll();
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
            "Delete student \"" + existing.getName() + "\" (" + existing.getStudentId() + ")?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.deleteStudent(selectedStudentId);
            clearForm();
            clearStudentDetails();
            refreshAll();
            showSuccess("Student deleted successfully.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void sortStudents() {
        if (service.isEmpty()) {
            showError("No students to sort.");
            return;
        }
        String option = (String) sortCombo.getSelectedItem();
        service.sortBy(option);
        applyFilters();
        showSuccess("Students sorted by " + option + ".");
    }

    private void applyFilters() {
        List<Student> filtered = service.filter(
            searchField.getText(),
            (String) gradeFilterCombo.getSelectedItem(),
            (String) statusFilterCombo.getSelectedItem()
        );
        tableModel.setStudents(filtered);
        recordCountLabel.setText(filtered.size() + " of " + service.getStudentCount() + " students");
    }

    private void refreshAll() {
        applyFilters();
        refreshStatistics();
        restyleCardTitle(formCard);
        restyleCardTitle(tableCard);
        restyleCardTitle(detailsCard);
        restyleCardTitle(analyticsCard);
    }

    private void refreshStatistics() {
        totalStudentsLabel.setText(String.valueOf(service.getStudentCount()));
        totalStudentsLabel.setForeground(theme.text);
        classAverageLabel.setForeground(theme.text);

        if (service.isEmpty()) {
            classAverageLabel.setText("0.00%");
            highestScorerLabel.setText("—");
            lowestScorerLabel.setText("—");
            gradeCountLabel.setText("Grade-wise: no data");
            topPerformersLabel.setText("<html>Top 3: —<br/>Bottom: —</html>");
            performanceSummaryLabel.setText(service.buildPerformanceSummary());
            performanceSummaryLabel.setForeground(theme.textMuted);
            chartPanel.setData(service.getGradeDistribution());
            return;
        }

        classAverageLabel.setText(String.format("%.2f%%", service.getClassAverage()));
        Student high = service.getHighestScorer();
        Student low = service.getLowestScorer();
        highestScorerLabel.setText(String.format(
            "<html>%s<br/><span style='font-size:10px;'>%.1f%% (%s)</span></html>",
            high.getName(), high.getPercentage(), high.getGrade()));
        lowestScorerLabel.setText(String.format(
            "<html>%s<br/><span style='font-size:10px;'>%.1f%% (%s)</span></html>",
            low.getName(), low.getPercentage(), low.getGrade()));
        highestScorerLabel.setForeground(theme.text);
        lowestScorerLabel.setForeground(theme.text);

        Map<String, Integer> dist = service.getGradeDistribution();
        StringBuilder gc = new StringBuilder("<html>Grade-wise: ");
        for (String g : GradeTrackerService.GRADE_ORDER) {
            gc.append(g).append("=").append(dist.get(g)).append("  ");
        }
        gc.append("</html>");
        gradeCountLabel.setText(gc.toString());
        gradeCountLabel.setForeground(theme.textMuted);

        StringBuilder top = new StringBuilder("<html><b>Top 3:</b> ");
        List<Student> tops = service.getTopPerformers(3);
        for (int i = 0; i < tops.size(); i++) {
            if (i > 0) top.append(", ");
            top.append(tops.get(i).getName());
        }
        top.append("<br/><b>Bottom:</b> ");
        List<Student> bottoms = service.getBottomPerformers(3);
        for (int i = 0; i < bottoms.size(); i++) {
            if (i > 0) top.append(", ");
            top.append(bottoms.get(i).getName());
        }
        top.append("</html>");
        topPerformersLabel.setText(top.toString());
        topPerformersLabel.setForeground(theme.textMuted);

        performanceSummaryLabel.setText(service.buildPerformanceSummary());
        performanceSummaryLabel.setForeground(theme.textMuted);
        chartPanel.setData(dist);
    }

    private void saveData() {
        try {
            Path path = Path.of(GradeTrackerService.DEFAULT_DATA_FILE);
            service.saveToCsv(path);
            showSuccess("Data saved to " + path.toAbsolutePath());
        } catch (Exception ex) {
            showError("Save failed: " + ex.getMessage());
        }
    }

    private void loadData(boolean replace) {
        try {
            Path path = Path.of(GradeTrackerService.DEFAULT_DATA_FILE);
            if (!java.nio.file.Files.exists(path)) {
                showError("No saved file found (" + GradeTrackerService.DEFAULT_DATA_FILE + ").");
                return;
            }
            if (replace && !service.isEmpty()) {
                int confirm = JOptionPane.showConfirmDialog(this,
                    "Replace current data with saved file?",
                    "Load Data", JOptionPane.YES_NO_OPTION);
                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            int count = service.loadFromCsv(path, replace);
            clearForm();
            clearStudentDetails();
            refreshAll();
            showSuccess("Loaded " + count + " student(s) from " + path.getFileName());
        } catch (Exception ex) {
            showError("Load failed: " + ex.getMessage());
        }
    }

    private void exportCsv() {
        if (service.isEmpty()) {
            showError("No students to export.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("students_export.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            service.saveToCsv(chooser.getSelectedFile().toPath());
            showSuccess("Exported to " + chooser.getSelectedFile().getName());
        } catch (Exception ex) {
            showError("Export failed: " + ex.getMessage());
        }
    }

    private void importCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            int count = service.loadFromCsv(chooser.getSelectedFile().toPath(), false);
            refreshAll();
            showSuccess("Imported " + count + " new student(s). Duplicates skipped.");
        } catch (Exception ex) {
            showError("Import failed: " + ex.getMessage());
        }
    }

    private void backupData() {
        try {
            Path path = Path.of(GradeTrackerService.BACKUP_DATA_FILE);
            service.backupTo(path);
            showSuccess("Backup created: " + path.toAbsolutePath());
        } catch (Exception ex) {
            showError("Backup failed: " + ex.getMessage());
        }
    }

    private void printReportCard() {
        if (selectedStudentId == null) {
            showError("Select a student to print their report card.");
            return;
        }
        Student s = service.findById(selectedStudentId);
        if (s == null) {
            showError("Student not found.");
            return;
        }
        String report = service.buildReportCard(s);
        JTextArea area = new JTextArea(report);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setEditable(false);
        try {
            boolean done = area.print();
            if (done) {
                showSuccess("Report card sent to printer.");
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "Report Card — " + s.getName(), JOptionPane.INFORMATION_MESSAGE);
            showError("Printing unavailable. Report shown on screen instead.");
        }
    }

    private void exitApplication() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to exit?", "Exit",
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
    }

    // =========================================================================
    // Form / details
    // =========================================================================

    private Student readStudentFromForm() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        if (!id.matches("[A-Za-z0-9_-]{1,20}")) {
            throw new IllegalArgumentException(
                "Student ID: letters, numbers, - or _ only (max 20).");
        }
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Student name is required.");
        }
        if (!name.matches("[A-Za-z ]{2,50}")) {
            throw new IllegalArgumentException(
                "Name must be 2–50 letters/spaces only.");
        }
        double[] marks = new double[Student.SUBJECTS.length];
        for (int i = 0; i < Student.SUBJECTS.length; i++) {
            String raw = markFields[i].getText().trim();
            if (raw.isEmpty()) {
                throw new IllegalArgumentException(Student.SUBJECTS[i] + " marks are required.");
            }
            try {
                double mark = Double.parseDouble(raw);
                if (mark < 0 || mark > 100) {
                    throw new IllegalArgumentException(
                        Student.SUBJECTS[i] + " marks must be between 0 and 100.");
                }
                marks[i] = mark;
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                    Student.SUBJECTS[i] + " marks must be a valid number.");
            }
        }
        return new Student(id, name, marks);
    }

    private void loadStudentIntoForm(Student student) {
        if (student == null) {
            return;
        }
        selectedStudentId = student.getStudentId();
        idField.setText(student.getStudentId());
        nameField.setText(student.getName());
        for (int i = 0; i < Student.SUBJECTS.length; i++) {
            double mark = student.getMark(i);
            markFields[i].setText(mark == Math.rint(mark)
                ? String.format("%.0f", mark) : String.format("%.2f", mark));
        }
    }

    private void showStudentDetails(Student s) {
        if (s == null) {
            clearStudentDetails();
            return;
        }
        avatarLabel.setText(initials(s.getName()));
        detailNameLabel.setText(s.getName());
        detailIdLabel.setText("ID: " + s.getStudentId() + "   •   Rank #" + service.getRank(s));
        gradeBadgeLabel.setText(s.getGrade());
        gradeBadgeLabel.setBackground(theme.purple);
        statusBadgeLabel.setText(s.getStatus());
        statusBadgeLabel.setBackground("Pass".equals(s.getStatus()) ? theme.success : theme.danger);
        detailTotalLabel.setText(fmt(s.getTotal()));
        detailAvgLabel.setText(fmt(s.getAverage()));
        detailPctLabel.setText(String.format("%.1f%%", s.getPercentage()));
        detailHighLabel.setText(fmt(s.getHighest()));
        detailLowLabel.setText(fmt(s.getLowest()));
        for (int i = 0; i < subjectBars.length; i++) {
            int v = (int) Math.round(s.getMark(i));
            subjectBars[i].setValue(v);
            subjectBars[i].setString(v + "%");
        }
    }

    private void clearStudentDetails() {
        avatarLabel.setText("--");
        detailNameLabel.setText("Select a student");
        detailIdLabel.setText("ID: —");
        gradeBadgeLabel.setText("—");
        statusBadgeLabel.setText("—");
        detailTotalLabel.setText("—");
        detailAvgLabel.setText("—");
        detailPctLabel.setText("—");
        detailHighLabel.setText("—");
        detailLowLabel.setText("—");
        if (subjectBars != null) {
            for (JProgressBar bar : subjectBars) {
                bar.setValue(0);
                bar.setString("0%");
            }
        }
    }

    private void clearForm() {
        selectedStudentId = null;
        idField.setText("");
        nameField.setText("");
        for (JTextField field : markFields) {
            field.setText("");
        }
        studentTable.clearSelection();
        idField.requestFocusInWindow();
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private static String fmt(double value) {
        return value == Math.rint(value)
            ? String.format("%.0f", value) : String.format("%.2f", value);
    }

    private void showSuccess(String message) {
        JOptionPane.showMessageDialog(this, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // =========================================================================
    // Doughnut chart (Java2D)
    // =========================================================================

    private static class DoughnutChartPanel extends JPanel {
        private Map<String, Integer> data = Map.of();
        private AppTheme theme;

        void setTheme(AppTheme theme) {
            this.theme = theme;
        }

        void setData(Map<String, Integer> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int total = 0;
            for (int v : data.values()) {
                total += v;
            }

            int size = Math.min(getWidth(), getHeight()) - 20;
            int x = (getWidth() - size) / 2;
            int y = 8;
            Color[] colors = theme != null ? theme.chartColors()
                : new Color[]{Color.GREEN, Color.BLUE, Color.MAGENTA, Color.CYAN, Color.ORANGE, Color.YELLOW, Color.RED};

            if (total == 0) {
                g2.setColor(theme != null ? theme.border : Color.LIGHT_GRAY);
                g2.setStroke(new BasicStroke(18f));
                g2.drawOval(x + 10, y + 10, size - 20, size - 20);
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
                if (e.getValue() <= 0) {
                    i++;
                    continue;
                }
                double extent = e.getValue() * 360.0 / total;
                g2.setColor(colors[i % colors.length]);
                g2.fill(new Arc2D.Double(x, y, size, size, start, -extent, Arc2D.PIE));
                start -= extent;
                i++;
            }

            // hole
            int hole = size / 2;
            g2.setColor(theme != null ? theme.card : Color.WHITE);
            g2.fillOval(x + hole / 2, y + hole / 2, hole, hole);

            g2.setColor(theme != null ? theme.text : Color.DARK_GRAY);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            String center = "Grades";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(center, (getWidth() - fm.stringWidth(center)) / 2, y + size / 2 + 4);
            g2.dispose();
        }
    }
}
