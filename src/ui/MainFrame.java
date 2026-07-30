package ui;

import db.SqliteManager;
import model.Student;
import service.StudentService;
import util.AppPreferences;
import util.Constants;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PrinterException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Main window — mockup-aligned nav, dashboard, footer tools.
 */
@SuppressWarnings({"serial", "this-escape"})
public class MainFrame extends JFrame {

    private final AppTheme theme = new AppTheme();
    private final StudentService service = new StudentService();
    private final DashboardPanel dashboard;

    private JPanel root;
    private JPanel headerPanel;
    private JPanel footerPanel;
    private JTextField searchField;
    private JComboBox<String> gradeFilter;
    private JComboBox<String> statusFilter;
    private JLabel headerClock;
    private JLabel footerLabel;
    private RoundedButton darkModeBtn;
    private RoundedButton refreshBtn;
    private RoundedButton subjectsBtn;
    private JLabel helpBtn;
    private RoundedButton exportBtn;
    private RoundedButton importBtn;
    private RoundedButton toolsBtn;
    private JLabel brandTitle;
    private JLabel brandSub;
    private JLabel logoLabel;
    private JLabel searchIcon;
    private JLabel gradeLbl;
    private JLabel statusLbl;
    private JLabel clockIcon;
    private boolean themeReady;

    public MainFrame() {
        setTitle(Constants.APP_NAME + "  |  " + Constants.APP_VERSION);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1200, 720));
        setLocationRelativeTo(null);
        setIconImage(createIcon());

        dashboard = new DashboardPanel(theme, service);

        root = new JPanel(new BorderLayout());
        setContentPane(root);
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(dashboard, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        wireForm();
        wireTableActions();
        bindShortcuts();
        themeReady = true;
        applyTheme();
        startClock();

        // Load theme from settings
        String savedTheme = SqliteManager.getInstance().getTheme();
        if ("dark".equalsIgnoreCase(savedTheme) && !theme.isDark()) {
            theme.applyDark();
        } else if ("light".equalsIgnoreCase(savedTheme) && theme.isDark()) {
            theme.applyLight();
        }
        applyTheme();

        try {
            service.initialize();
            dashboard.applySubjects(service.getSubjects());
            
            // Generate auto-generated ID for form on startup
            dashboard.getFormPanel().clearForm();
            refreshAll();
        } catch (Exception ex) {
            ex.printStackTrace(System.err);
            showError("Failed to initialize SQLite database storage.\n\n"
                + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }

        SwingUtilities.invokeLater(this::maybeShowWelcome);
    }

    private JPanel buildHeader() {
        headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBorder(new EmptyBorder(10, 18, 10, 18));
        // Height follows content so controls are never clipped

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        brand.setOpaque(false);

        logoLabel = new JLabel("SGT", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(theme.primary);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logoLabel.setOpaque(false);
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        logoLabel.setPreferredSize(new Dimension(40, 40));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 0));
        titles.setOpaque(false);
        brandTitle = new JLabel(Constants.APP_NAME);
        brandTitle.setFont(AppTheme.FONT_TITLE);
        brandSub = new JLabel(Constants.APP_SUBTITLE);
        brandSub.setFont(AppTheme.FONT_SUBTITLE);
        titles.add(brandTitle);
        titles.add(brandSub);
        brand.add(logoLabel);
        brand.add(titles);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        actions.setOpaque(false);

        searchIcon = new JLabel("\uD83D\uDD0D");
        searchIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        searchField = new JTextField(18);
        AppTheme.clampHeight(searchField, 220, AppTheme.CTRL_H);
        searchField.setToolTipText("Search instantly by Student ID, Name, or Grade (e.g. A+, B, F).");
        searchField.putClientProperty("JTextField.placeholderText", "Search ID, name, or grade…");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });

        gradeLbl = new JLabel("Grade");
        gradeLbl.setFont(AppTheme.FONT_BOLD_SMALL);
        gradeFilter = new JComboBox<>(new String[]{
            "All Grades", "A+", "A", "B+", "B", "C", "D", "F"});
        AppTheme.clampCombo(gradeFilter, 110);
        gradeFilter.setToolTipText("Filter records by grade.");
        gradeFilter.addActionListener(e -> applyFilters());

        statusLbl = new JLabel("Status");
        statusLbl.setFont(AppTheme.FONT_BOLD_SMALL);
        statusFilter = new JComboBox<>(new String[]{"All Status", "Pass", "Fail"});
        AppTheme.clampCombo(statusFilter, 100);
        statusFilter.setToolTipText("Filter records by pass/fail status.");
        statusFilter.addActionListener(e -> applyFilters());

        refreshBtn = new RoundedButton("Refresh", theme.primary, Color.WHITE);
        refreshBtn.setPreferredSize(new Dimension(96, 36));
        refreshBtn.setMaximumSize(new Dimension(96, 36));
        refreshBtn.setToolTipText("Reload all student records.");
        refreshBtn.addActionListener(e -> refreshAll());

        subjectsBtn = new RoundedButton("Settings", theme.neutral, Color.WHITE);
        subjectsBtn.setPreferredSize(new Dimension(96, 36));
        subjectsBtn.setMaximumSize(new Dimension(96, 36));
        subjectsBtn.setToolTipText("Manage application settings and subjects.");
        subjectsBtn.addActionListener(e -> openSettings());

        helpBtn = new JLabel(" ?", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(theme.primarySoft);
                g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                g2.setColor(theme.primary);
                g2.drawOval(2, 2, getWidth() - 5, getHeight() - 5);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        helpBtn.setOpaque(false);
        helpBtn.setForeground(theme.primary);
        helpBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        helpBtn.setPreferredSize(new Dimension(32, 32));
        helpBtn.setToolTipText("Need help? Click here to learn how to use the application.");
        helpBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        helpBtn.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openHelp(); }
        });

        darkModeBtn = new RoundedButton("Dark", theme.neutral, Color.WHITE);
        darkModeBtn.setPreferredSize(new Dimension(84, 36));
        darkModeBtn.setMaximumSize(new Dimension(84, 36));
        darkModeBtn.setToolTipText("Switch application theme.");
        darkModeBtn.addActionListener(e -> toggleTheme());

        clockIcon = new JLabel("\uD83D\uDCC5");
        clockIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        headerClock = new JLabel();
        headerClock.setFont(new Font("Segoe UI", Font.BOLD, 12));

        actions.add(searchIcon);
        actions.add(searchField);
        actions.add(gradeLbl);
        actions.add(gradeFilter);
        actions.add(statusLbl);
        actions.add(statusFilter);
        actions.add(refreshBtn);
        actions.add(subjectsBtn);
        actions.add(helpBtn);
        actions.add(darkModeBtn);
        actions.add(clockIcon);
        actions.add(headerClock);

        headerPanel.add(brand, BorderLayout.WEST);
        headerPanel.add(actions, BorderLayout.EAST);
        return headerPanel;
    }

    private JPanel buildFooter() {
        footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBorder(new EmptyBorder(8, 18, 8, 18));
        footerLabel = new JLabel("Java Swing  |  Standalone JSON Storage  |  Version " + Constants.APP_VERSION, SwingConstants.CENTER);
        footerLabel.setFont(AppTheme.FONT_SMALL);

        footerPanel.add(footerLabel, BorderLayout.CENTER);
        return footerPanel;
    }

    private RoundedButton outlineBtn(String text) {
        RoundedButton b = new RoundedButton(text, new Color(0xE2, 0xE8, 0xF0), new Color(0x33, 0x41, 0x55));
        b.setPreferredSize(new Dimension(110, 32));
        b.setMaximumSize(new Dimension(110, 32));
        b.setArc(8);
        return b;
    }

    private void showSettingsMenu(JComponent anchor) {
        JPopupMenu menu = new JPopupMenu();
        menu.add(item("Sort by Name", e -> sortBy("Name")));
        menu.add(item("Sort by Percentage", e -> sortBy("Percentage")));
        menu.add(item("Sort by Average", e -> sortBy("Average")));
        menu.add(item("Sort by Highest Marks", e -> sortBy("Highest Marks")));
        menu.add(item("Sort by Lowest Marks", e -> sortBy("Lowest Marks")));
        menu.addSeparator();
        menu.add(item("Save CSV", e -> {
            try {
                service.saveDefaultCsv();
                showSuccess("Saved to " + Constants.DEFAULT_CSV);
            } catch (Exception ex) { showError(ex.getMessage()); }
        }));
        menu.add(item("Load CSV", e -> {
            try {
                StudentService.ImportSummary summary = service.importCsv(Path.of(Constants.DEFAULT_CSV), true);
                refreshAll();
                showImportSummary(summary);
            } catch (Exception ex) { showError(ex.getMessage()); }
        }));
        menu.add(item("Backup", e -> {
            try {
                service.backupCsv();
                showSuccess("Backup saved to " + Constants.BACKUP_CSV);
            } catch (Exception ex) { showError(ex.getMessage()); }
        }));
        menu.addSeparator();
        menu.add(item("Print Report", e -> printReport()));
        menu.add(item("Save PDF", e -> savePdf()));
        menu.add(item("Reset Filters", e -> {
            searchField.setText("");
            gradeFilter.setSelectedIndex(0);
            statusFilter.setSelectedIndex(0);
            dashboard.resetFilters();
            refreshAll();
        }));
        menu.addSeparator();
        menu.add(item("Exit", e -> {
            int ok = JOptionPane.showConfirmDialog(this, "Exit application?", "Exit",
                JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                dispose();
                System.exit(0);
            }
        }));
        menu.show(anchor, 0, -menu.getPreferredSize().height);
    }

    private JMenuItem item(String text, java.awt.event.ActionListener al) {
        JMenuItem mi = new JMenuItem(text);
        mi.addActionListener(al);
        return mi;
    }

    private void openSettings() {
        SettingsDialog dialog = new SettingsDialog(this, theme, service, new SettingsDialog.Actions() {
            @Override public void onThemeToggle() { toggleTheme(); }
            @Override public void onExport() { doExport(); }
            @Override public void onImport() { doImport(); }
            @Override public void onOpenHelp() { openHelp(); }
        });
        dialog.setVisible(true);
        if (dialog.isSubjectsChanged()) {
            try {
                dashboard.applySubjects(service.getSubjects());
                dashboard.clearDetails();
                dashboard.getFormPanel().clearForm();
                refreshAll();
            } catch (Exception ex) {
                showError("Failed to refresh after subject changes: " + ex.getMessage());
            }
        }
    }

    private void openHelp() {
        DialogSupport.HelpDialog help = new DialogSupport.HelpDialog(this, theme);
        help.setVisible(true);
    }

    private void maybeShowWelcome() {
        if (!AppPreferences.shouldShowWelcome()) {
            return;
        }
        DialogSupport.WelcomeDialog welcome = new DialogSupport.WelcomeDialog(this, theme);
        welcome.setVisible(true);
        if (welcome.isDontShowAgain()) {
            AppPreferences.setShowWelcome(false);
        }
        if (welcome.getChoice() == DialogSupport.WelcomeDialog.Choice.HELP) {
            openHelp();
        }
    }

    private void toggleTheme() {
        theme.toggle();
        darkModeBtn.setText(theme.isDark() ? "Light" : "Dark");
        applyTheme();
    }

    private void openSubjectManagement() {
        openSettings();
    }

    private void sortBy(String option) {
        dashboard.getFormPanel().setSortOption(option);
        service.setSortOption(option);
        refreshAll();
        showSuccess("Sorted by " + option + ".");
    }

    private void doExport() {
        JFileChooser chooser = new JFileChooser(new java.io.File(Constants.DEFAULT_CSV).getParentFile());
        chooser.setSelectedFile(new java.io.File("students_export.json"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("JSON Files (*.json)", "json"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setFileFilter(chooser.getChoosableFileFilters()[0]);
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        
        java.io.File file = chooser.getSelectedFile();
        String pathStr = file.getAbsolutePath();
        try {
            if (pathStr.toLowerCase().endsWith(".json")) {
                service.exportJson(file.toPath());
            } else {
                if (!pathStr.toLowerCase().endsWith(".csv")) {
                    file = new java.io.File(pathStr + ".csv");
                }
                service.exportCsv(file.toPath());
            }
            showSuccess("Exported successfully.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void doImport() {
        JFileChooser chooser = new JFileChooser(new java.io.File(Constants.DEFAULT_CSV).getParentFile());
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("JSON Files (*.json)", "json"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setFileFilter(chooser.getChoosableFileFilters()[0]);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        
        java.io.File file = chooser.getSelectedFile();
        try {
            StudentService.ImportSummary summary;
            if (file.getName().toLowerCase().endsWith(".json")) {
                summary = service.importJson(file.toPath(), true);
            } else {
                summary = service.importCsv(file.toPath(), true);
            }
            refreshAll();
            showImportSummary(summary);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void wireTableActions() {
        dashboard.setRowActionListener(new StudentTablePanel.RowActionListener() {
            @Override
            public void onView(Student student) {
                dashboard.selectAndShow(student);
            }

            @Override
            public void onUpdate(Student student) {
                dashboard.selectAndShow(student);
            }

            @Override
            public void onDelete(Student student) {
                if (student == null) return;
                int ok = JOptionPane.showConfirmDialog(MainFrame.this,
                    "Are you sure you want to delete this student?\nThis action cannot be undone.",
                    "Delete Student",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ok != JOptionPane.YES_OPTION) return;
                try {
                    service.deleteStudent(student.getStudentId());
                    dashboard.getFormPanel().clearForm();
                    dashboard.clearDetails();
                    refreshAll();
                    showSuccess("Student deleted.");
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }
        });
    }

    private void wireForm() {
        dashboard.getFormPanel().setFormListener(new StudentFormPanel.FormListener() {
            @Override public void onAdd(String id, String name, String[] marks) {
                try {
                    service.addStudent(id, name, marks);
                    dashboard.getFormPanel().clearForm();
                    dashboard.clearDetails();
                    refreshAll();
                    showSuccess("Student added successfully.");
                } catch (Exception ex) { showError(ex.getMessage()); }
            }

            @Override public void onUpdate(String id, String name, String[] marks) {
                String selected = dashboard.getFormPanel().getSelectedId();
                if (selected == null) {
                    showError("Select a student from the table to update.");
                    return;
                }
                try {
                    service.updateStudent(selected, id, name, marks);
                    dashboard.getFormPanel().setSelectedId(id);
                    refreshAll();
                    showSuccess("Student updated successfully.");
                } catch (Exception ex) { showError(ex.getMessage()); }
            }

            @Override public void onDelete() {
                String selected = dashboard.getFormPanel().getSelectedId();
                if (selected == null) {
                    showError("Select a student to delete.");
                    return;
                }
                int ok = JOptionPane.showConfirmDialog(MainFrame.this,
                    "Are you sure you want to delete this student?\nThis action cannot be undone.",
                    "Delete Student",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ok != JOptionPane.YES_OPTION) return;
                try {
                    service.deleteStudent(selected);
                    dashboard.getFormPanel().clearForm();
                    dashboard.clearDetails();
                    refreshAll();
                    showSuccess("Student deleted.");
                } catch (Exception ex) { showError(ex.getMessage()); }
            }

            @Override public void onClear() {
                dashboard.getFormPanel().clearForm();
                dashboard.clearDetails();
            }

            @Override public void onSort(String option) { sortBy(option); }

            @Override public void onSave() {
                try {
                    service.saveDefaultCsv();
                    showSuccess("Saved to " + Constants.DEFAULT_CSV);
                } catch (Exception ex) { showError(ex.getMessage()); }
            }

            @Override public void onLoad() {
                try {
                    StudentService.ImportSummary summary = service.importCsv(Path.of(Constants.DEFAULT_CSV), true);
                    refreshAll();
                    showImportSummary(summary);
                } catch (Exception ex) { showError(ex.getMessage()); }
            }

            @Override public void onExport() { doExport(); }
            @Override public void onImport() { doImport(); }

            @Override public void onBackup() {
                try {
                    service.backupCsv();
                    showSuccess("Backup saved to " + Constants.BACKUP_CSV);
                } catch (Exception ex) { showError(ex.getMessage()); }
            }

            @Override public void onPrint() { printReport(); }
            @Override public void onPdf() { savePdf(); }

            @Override public void onExit() {
                int ok = JOptionPane.showConfirmDialog(MainFrame.this,
                    "Exit application?", "Exit", JOptionPane.YES_NO_OPTION);
                if (ok == JOptionPane.YES_OPTION) {
                    dispose();
                    System.exit(0);
                }
            }

            @Override public void onResetFilters() {
                searchField.setText("");
                gradeFilter.setSelectedIndex(0);
                statusFilter.setSelectedIndex(0);
                dashboard.resetFilters();
                refreshAll();
            }
        });
    }

    private void applyFilters() {
        dashboard.setFilters(
            searchField.getText(),
            (String) gradeFilter.getSelectedItem(),
            (String) statusFilter.getSelectedItem());
        refreshAll();
    }

    private void refreshAll() {
        try {
            dashboard.refresh();
        } catch (Exception ex) {
            showError("Refresh failed: " + ex.getMessage());
        }
    }

    private void printReport() {
        String id = dashboard.getFormPanel().getSelectedId();
        if (id == null) {
            showError("Select a student to print.");
            return;
        }
        try {
            Student s = service.findById(id);
            if (s == null) {
                showError("Student not found.");
                return;
            }
            JTextArea area = new JTextArea(service.buildReportCard(s));
            area.setFont(new Font("Monospaced", Font.PLAIN, 12));
            try {
                if (area.print()) showSuccess("Report sent to printer.");
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, new JScrollPane(area),
                    "Report Card", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void savePdf() {
        String id = dashboard.getFormPanel().getSelectedId();
        if (id == null) {
            showError("Select a student to save PDF.");
            return;
        }
        JFileChooser chooser = new JFileChooser(new java.io.File(Constants.DEFAULT_CSV).getParentFile());
        chooser.setSelectedFile(new java.io.File(id + "_report.pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("PDF", "pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            Student s = service.findById(id);
            service.exportPdf(s, chooser.getSelectedFile().toPath());
            showSuccess("PDF saved.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void applyTheme() {
        if (!themeReady) return;
        root.setBackground(theme.background);
        headerPanel.setBackground(theme.headerBg);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, theme.border),
            new EmptyBorder(10, 18, 10, 18)));
        footerPanel.setBackground(theme.headerBg);
        footerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, theme.border),
            new EmptyBorder(8, 18, 8, 18)));

        brandTitle.setForeground(theme.headerText);
        brandSub.setForeground(theme.textMuted);
        footerLabel.setForeground(theme.textMuted);
        headerClock.setForeground(theme.textMuted);
        gradeLbl.setForeground(theme.textMuted);
        statusLbl.setForeground(theme.textMuted);

        searchField.setBackground(theme.fieldBg);
        searchField.setForeground(theme.text);
        searchField.setCaretColor(theme.text);
        searchField.setBorder(BorderFactory.createCompoundBorder(
            new UiCards.RoundedLineBorder(theme.border, 8),
            new EmptyBorder(6, 10, 6, 10)));

        gradeFilter.setBackground(theme.fieldBg);
        gradeFilter.setForeground(theme.text);
        statusFilter.setBackground(theme.fieldBg);
        statusFilter.setForeground(theme.text);
        AppTheme.clampCombo(gradeFilter, 110);
        AppTheme.clampCombo(statusFilter, 100);

        refreshBtn.setColors(theme.primary);
        subjectsBtn.setColors(theme.neutral);
        darkModeBtn.setColors(theme.neutral);
        darkModeBtn.setText(theme.isDark() ? "Light" : "Dark");
        if (helpBtn != null) {
            helpBtn.setForeground(theme.primary);
            helpBtn.repaint();
        }

        Color outlineBg = theme.isDark() ? theme.border : new Color(0xE2, 0xE8, 0xF0);
        Color outlineFg = theme.text;
        if (exportBtn != null) {
            exportBtn.setColors(outlineBg);
            exportBtn.setForeground(outlineFg);
        }
        if (importBtn != null) {
            importBtn.setColors(outlineBg);
            importBtn.setForeground(outlineFg);
        }
        if (toolsBtn != null) {
            toolsBtn.setColors(outlineBg);
            toolsBtn.setForeground(outlineFg);
        }

        logoLabel.repaint();
        dashboard.applyTheme();
        repaint();
    }

    private void bindShortcuts() {
        JComponent rp = getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK), "save");
        rp.getActionMap().put("save", act(e -> {
            try {
                service.saveDefaultCsv();
                showSuccess("Saved to " + Constants.DEFAULT_CSV);
            } catch (Exception ex) { showError(ex.getMessage()); }
        }));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refresh");
        rp.getActionMap().put("refresh", act(e -> refreshAll()));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK), "find");
        rp.getActionMap().put("find", act(e -> searchField.requestFocusInWindow()));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.CTRL_DOWN_MASK), "export");
        rp.getActionMap().put("export", act(e -> {
            try {
                service.exportCsv(Path.of("students_export.csv"));
                showSuccess("Exported to students_export.csv");
            } catch (Exception ex) { showError(ex.getMessage()); }
        }));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_P, KeyEvent.CTRL_DOWN_MASK), "print");
        rp.getActionMap().put("print", act(e -> printReport()));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "del");
        rp.getActionMap().put("del", act(e -> {
            String id = dashboard.getFormPanel().getSelectedId();
            if (id == null) return;
            int ok = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this student?\nThis action cannot be undone.",
                "Delete Student",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok == JOptionPane.YES_OPTION) {
                try {
                    service.deleteStudent(id);
                    dashboard.getFormPanel().clearForm();
                    dashboard.clearDetails();
                    refreshAll();
                } catch (Exception ex) { showError(ex.getMessage()); }
            }
        }));
    }

    private AbstractAction act(java.util.function.Consumer<ActionEvent> c) {
        return new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { c.accept(e); }
        };
    }

    private void startClock() {
        DateTimeFormatter full = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy  HH:mm:ss");
        Timer t = new Timer(1000, e -> headerClock.setText(LocalDateTime.now().format(full)));
        t.setInitialDelay(0);
        t.start();
    }

    private BufferedImage createIcon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0x25, 0x63, 0xEB));
        g2.fillRoundRect(0, 0, 64, 64, 16, 16);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("SGT", (64 - fm.stringWidth("SGT")) / 2, (64 + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
        return img;
    }

    private void showSuccess(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String msg) {
        String title = (msg != null && (msg.contains("required") || msg.contains("must be")
            || msg.contains("letters") || msg.contains("marks")))
            ? "Validation" : "Error";
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showImportSummary(StudentService.ImportSummary summary) {
        String msg = "Import Completed Successfully\n\n"
            + "Records Imported : " + summary.imported + "\n"
            + "Records Skipped  : " + summary.skipped + "\n"
            + "Invalid Rows     : " + summary.invalid + "\n"
            + "Time Taken       : " + summary.timeTakenMs + " ms";
        JOptionPane.showMessageDialog(this, msg, "Import Summary", JOptionPane.INFORMATION_MESSAGE);
    }
}
