package ui;

import db.DatabaseConnection;
import model.Student;
import service.StudentService;
import util.Constants;

import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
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
import java.awt.image.BufferedImage;
import java.awt.print.PrinterException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Application main window — header, dashboard, footer.
 */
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
    private JLabel footerDate;
    private JLabel footerClock;
    private RoundedButton darkModeBtn;

    public MainFrame() {
        setTitle(Constants.APP_NAME + "  |  CodeAlpha  |  " + Constants.APP_VERSION);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1360, 800));
        setLocationRelativeTo(null);
        setIconImage(createIcon());

        dashboard = new DashboardPanel(theme, service);

        root = new JPanel(new BorderLayout());
        setContentPane(root);
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(dashboard, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        wireForm();
        bindShortcuts();
        applyTheme();
        startClock();

        // Startup: connect with full diagnostics (driver / auth / DB / schema)
        DatabaseConnection.ConnectionResult dbResult = DatabaseConnection.connectWithDiagnostics();
        if (!dbResult.success) {
            System.err.println("[DB] Startup connection failed.");
            if (dbResult.exceptionMessage != null) {
                System.err.println("[DB] SQLException: " + dbResult.exceptionMessage);
            }
            showError(dbResult.message);
        } else {
            try {
                service.initialize();
                refreshAll();
                if (dbResult.databaseCreated) {
                    showSuccess(dbResult.message
                        + "\n\nOptional: import sample rows via database/database.sql");
                }
            } catch (Exception ex) {
                ex.printStackTrace(System.err);
                showError("Connected to MySQL, but initialization failed.\n\n"
                    + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        }
    }

    private JPanel buildHeader() {
        headerPanel = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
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
        JLabel logo = new JLabel("SGT", SwingConstants.CENTER);
        logo.setOpaque(true);
        logo.setBackground(Color.WHITE);
        logo.setForeground(new Color(25, 118, 210));
        logo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        logo.setPreferredSize(new Dimension(46, 46));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel title = new JLabel(Constants.APP_NAME);
        title.setFont(AppTheme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel(Constants.APP_SUBTITLE);
        sub.setFont(AppTheme.FONT_SUBTITLE);
        sub.setForeground(new Color(220, 230, 255));
        titles.add(title);
        titles.add(sub);
        brand.add(logo);
        brand.add(titles);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        actions.setOpaque(false);

        searchField = new JTextField(14);
        searchField.setPreferredSize(new Dimension(180, 34));
        searchField.setToolTipText("Search by ID or Name (live)");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });

        gradeFilter = new JComboBox<>(new String[]{
            "All Grades", "A+", "A", "B+", "B", "C", "D", "F"});
        statusFilter = new JComboBox<>(new String[]{"All Status", "Pass", "Fail"});
        gradeFilter.setPreferredSize(new Dimension(110, 32));
        statusFilter.setPreferredSize(new Dimension(100, 32));
        gradeFilter.addActionListener(e -> applyFilters());
        statusFilter.addActionListener(e -> applyFilters());

        RoundedButton refreshBtn = new RoundedButton("Refresh", new Color(255, 255, 255, 50), Color.WHITE);
        refreshBtn.setToolTipText("Refresh (F5)");
        refreshBtn.addActionListener(e -> refreshAll());

        darkModeBtn = new RoundedButton("Dark", new Color(255, 255, 255, 50), Color.WHITE);
        darkModeBtn.setToolTipText("Toggle Dark / Light mode");
        darkModeBtn.addActionListener(e -> {
            theme.toggle();
            darkModeBtn.setText(theme.isDark() ? "Light" : "Dark");
            applyTheme();
        });

        headerClock = new JLabel();
        headerClock.setFont(new Font("Segoe UI", Font.BOLD, 12));
        headerClock.setForeground(Color.WHITE);

        actions.add(searchField);
        actions.add(gradeFilter);
        actions.add(statusFilter);
        actions.add(refreshBtn);
        actions.add(darkModeBtn);
        actions.add(headerClock);

        headerPanel.add(brand, BorderLayout.WEST);
        headerPanel.add(actions, BorderLayout.EAST);
        return headerPanel;
    }

    private JPanel buildFooter() {
        footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBorder(new EmptyBorder(8, 18, 8, 18));
        JLabel left = new JLabel(Constants.APP_VERSION
            + "  •  Built with Java Swing + JDBC/MySQL  •  CodeAlpha Internship");
        left.setFont(AppTheme.FONT_SMALL);
        left.setForeground(new Color(200, 210, 230));
        footerDate = new JLabel();
        footerClock = new JLabel();
        footerDate.setFont(AppTheme.FONT_BOLD_SMALL);
        footerClock.setFont(AppTheme.FONT_BOLD_SMALL);
        footerDate.setForeground(Color.WHITE);
        footerClock.setForeground(Color.WHITE);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        right.setOpaque(false);
        right.add(footerDate);
        right.add(footerClock);
        footerPanel.add(left, BorderLayout.WEST);
        footerPanel.add(right, BorderLayout.EAST);
        return footerPanel;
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
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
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
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onDelete() {
                String selected = dashboard.getFormPanel().getSelectedId();
                if (selected == null) {
                    showError("Select a student to delete.");
                    return;
                }
                int ok = JOptionPane.showConfirmDialog(MainFrame.this,
                    "Delete student " + selected + "?", "Confirm Delete",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ok != JOptionPane.YES_OPTION) return;
                try {
                    service.deleteStudent(selected);
                    dashboard.getFormPanel().clearForm();
                    dashboard.clearDetails();
                    refreshAll();
                    showSuccess("Student deleted.");
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onClear() {
                dashboard.getFormPanel().clearForm();
                dashboard.clearDetails();
            }

            @Override public void onSort(String option) {
                service.setSortOption(option);
                refreshAll();
                showSuccess("Sorted by " + option + ".");
            }

            @Override public void onSave() {
                try {
                    service.saveDefaultCsv();
                    showSuccess("Saved to " + Constants.DEFAULT_CSV);
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onLoad() {
                try {
                    int n = service.importCsv(Path.of(Constants.DEFAULT_CSV), true);
                    refreshAll();
                    showSuccess("Loaded / imported " + n + " record(s) from " + Constants.DEFAULT_CSV);
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onExport() {
                JFileChooser chooser = new JFileChooser();
                chooser.setSelectedFile(new java.io.File("students_export.csv"));
                chooser.setFileFilter(new FileNameExtensionFilter("CSV", "csv"));
                if (chooser.showSaveDialog(MainFrame.this) != JFileChooser.APPROVE_OPTION) return;
                try {
                    service.exportCsv(chooser.getSelectedFile().toPath());
                    showSuccess("Exported successfully.");
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onImport() {
                JFileChooser chooser = new JFileChooser();
                chooser.setFileFilter(new FileNameExtensionFilter("CSV", "csv"));
                if (chooser.showOpenDialog(MainFrame.this) != JFileChooser.APPROVE_OPTION) return;
                try {
                    int n = service.importCsv(chooser.getSelectedFile().toPath(), true);
                    refreshAll();
                    showSuccess("Imported " + n + " student(s).");
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onBackup() {
                try {
                    service.backupCsv();
                    showSuccess("Backup saved to " + Constants.BACKUP_CSV);
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }

            @Override public void onPrint() {
                printReport();
            }

            @Override public void onPdf() {
                savePdf();
            }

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
                if (area.print()) {
                    showSuccess("Report sent to printer.");
                }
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
        JFileChooser chooser = new JFileChooser();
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
        root.setBackground(theme.background);
        footerPanel.setBackground(theme.primaryDark);
        headerPanel.repaint();
        searchField.setBackground(theme.fieldBg);
        searchField.setForeground(theme.text);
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
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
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
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        }));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_P, KeyEvent.CTRL_DOWN_MASK), "print");
        rp.getActionMap().put("print", act(e -> printReport()));
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "del");
        rp.getActionMap().put("del", act(e -> {
            String id = dashboard.getFormPanel().getSelectedId();
            if (id == null) {
                return;
            }
            int ok = JOptionPane.showConfirmDialog(this, "Delete " + id + "?",
                "Delete", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                try {
                    service.deleteStudent(id);
                    dashboard.getFormPanel().clearForm();
                    dashboard.clearDetails();
                    refreshAll();
                } catch (Exception ex) {
                    showError(ex.getMessage());
                }
            }
        }));
    }

    private AbstractAction act(java.util.function.Consumer<ActionEvent> c) {
        return new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { c.accept(e); }
        };
    }

    private void startClock() {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");
        DateTimeFormatter tf = DateTimeFormatter.ofPattern("HH:mm:ss");
        DateTimeFormatter full = DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm:ss");
        Timer t = new Timer(1000, e -> {
            LocalDateTime now = LocalDateTime.now();
            headerClock.setText(now.format(full));
            footerDate.setText(now.format(df));
            footerClock.setText(now.format(tf));
        });
        t.setInitialDelay(0);
        t.start();
    }

    private BufferedImage createIcon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(25, 118, 210));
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
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
