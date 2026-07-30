package ui;

import service.StudentService;
import db.SqliteManager;
import util.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/**
 * Settings hub — General, Subjects, Theme, Storage & Backups, Import/Export, About.
 */
@SuppressWarnings({"serial", "this-escape"})
public class SettingsDialog extends javax.swing.JDialog {

    public interface Actions {
        void onThemeToggle();
        void onExport();
        void onImport();
        void onOpenHelp();
    }

    private final AppTheme theme;
    private final StudentService service;
    private final Actions actions;
    private final SubjectManagementPanel subjectPanel;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);
    private final DefaultListModel<String> navModel = new DefaultListModel<>();
    private final JList<String> nav = new JList<>(navModel);
    private boolean subjectsChanged;

    // Local settings page component fields for styling
    private javax.swing.JCheckBox autoBackupChk;
    private JTextField locField;
    private JLabel locLbl;
    private JLabel resetLbl;
    private JLabel resetDesc;
    private RoundedButton resetBtn;
    private RoundedButton browseBtn;

    public SettingsDialog(Frame owner, AppTheme theme, StudentService service, Actions actions) {
        super(owner, "Settings", true);
        this.theme = theme;
        this.service = service;
        this.actions = actions;
        this.subjectPanel = new SubjectManagementPanel(theme, service.subjects());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(720, 520));
        setLocationRelativeTo(owner);
        build();
        DialogSupport.bindEscapeToClose(this);
        applyTheme();
        pack();
        setSize(760, 560);
    }

    public boolean isSubjectsChanged() {
        return subjectsChanged || subjectPanel.isSaved();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(14, 0));
        root.setBorder(new EmptyBorder(16, 16, 14, 16));

        String[] sections = {
            "General", "Subject Management", "Theme", "Storage & Backups", "Import / Export", "About"
        };
        for (String s : sections) navModel.addElement(s);
        nav.setSelectedIndex(0);
        nav.setFont(AppTheme.FONT_BODY);
        nav.setFixedCellHeight(36);
        nav.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        nav.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && nav.getSelectedValue() != null) {
                cards.show(cardHost, nav.getSelectedValue());
            }
        });
        JScrollPane navScroll = new JScrollPane(nav);
        navScroll.setPreferredSize(new Dimension(180, 0));
        navScroll.setBorder(BorderFactory.createLineBorder(theme.border));

        cardHost.add(infoPage(
            "General",
            "Workspace overview and daily workflow tips.",
            "Use the left form to add or update students, the center table (and Students list) to browse records, "
                + "and Student Details / Analytics for performance insights.<br/><br/>"
                + "Tip: double-click a row to open details, or right-click for View / Update / Delete.",
            actionRow(btn("Open Help Guide", theme.primary, e -> actions.onOpenHelp()))
        ), "General");

        JPanel subjectsPage = new JPanel(new BorderLayout(0, 10));
        subjectsPage.setOpaque(false);
        subjectsPage.add(sectionHeader(
            "Subject Management",
            "Add, rename, delete, or reorder subjects. Changes apply to forms, details, analytics, and calculations."),
            BorderLayout.NORTH);
        subjectsPage.add(subjectPanel, BorderLayout.CENTER);
        cardHost.add(subjectsPage, "Subject Management");

        cardHost.add(infoPage(
            "Theme",
            "Appearance preferences for comfortable long sessions.",
            "Light theme keeps a bright dashboard. Dark theme reduces glare in low light. "
                + "You can also toggle theme from the top navigation bar.",
            actionRow(btn("Toggle Light / Dark", theme.neutral, e -> {
                actions.onThemeToggle();
                SqliteManager.getInstance().setTheme(theme.isDark() ? "dark" : "light");
                applyTheme();
                subjectPanel.applyTheme();
            }))
        ), "Theme");

        cardHost.add(storagePage(), "Storage & Backups");

        cardHost.add(infoPage(
            "Import / Export",
            "Move student data between files and the local storage.",
            "Export creates a CSV or JSON file with current students and subject marks. "
                + "Import loads records into the local application storage. Existing IDs will merge safely. "
                + "Tools menu also offers Save CSV, Load CSV, and Backup.",
            actionRow(
                btn("Export Data", theme.primary, e -> actions.onExport()),
                btn("Import Data", theme.neutral, e -> actions.onImport())
            )
        ), "Import / Export");

        cardHost.add(infoPage(
            "About",
            Constants.APP_NAME,
            Constants.APP_SUBTITLE + "<br/><br/>"
                + "Version: " + Constants.APP_VERSION + "<br/>"
                + "Author: " + Constants.APP_AUTHOR + "<br/>"
                + "<a href='" + Constants.APP_GITHUB + "'>" + Constants.APP_GITHUB + "</a><br/><br/>"
                + "Standalone Local JSON Storage Edition.",
            null
        ), "About");

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        RoundedButton close = btn("Close", theme.primary, e -> {
            subjectsChanged = subjectPanel.isSaved() || subjectsChanged;
            dispose();
        });
        footer.add(close);

        root.add(navScroll, BorderLayout.WEST);
        root.add(cardHost, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
        cards.show(cardHost, "General");
    }

    private JPanel storagePage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(4, 8, 4, 4));
        page.add(sectionHeader("Storage & Backups", "Manage automatic backups, backup folder path, and data reset."), BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new javax.swing.BoxLayout(center, javax.swing.BoxLayout.Y_AXIS));

        // Auto Backup checkbox
        autoBackupChk = new javax.swing.JCheckBox("Enable Auto Backup on Save/Update/Delete");
        autoBackupChk.setFont(AppTheme.FONT_BODY);
        autoBackupChk.setForeground(theme.text);
        autoBackupChk.setOpaque(false);
        autoBackupChk.setSelected(SqliteManager.getInstance().isAutoBackup());
        autoBackupChk.addActionListener(e -> {
            SqliteManager.getInstance().setAutoBackup(autoBackupChk.isSelected());
        });

        // Backup Location path & Browse button
        locLbl = new JLabel("Backup Folder Location:");
        locLbl.setFont(AppTheme.FONT_BOLD_SMALL);
        locLbl.setForeground(theme.textMuted);
        
        locField = new JTextField(SqliteManager.getInstance().getBackupLocation());
        locField.setFont(AppTheme.FONT_BODY);
        locField.setEditable(false);
        locField.setBackground(theme.fieldBg);
        locField.setForeground(theme.text);
        locField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(theme.border),
            new EmptyBorder(4, 8, 4, 8)
        ));
        
        browseBtn = btn("Browse...", theme.neutral, e -> {
            JFileChooser chooser = new JFileChooser(locField.getText());
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                String path = chooser.getSelectedFile().getAbsolutePath();
                locField.setText(path);
                SqliteManager.getInstance().setBackupLocation(path);
            }
        });
        browseBtn.setPreferredSize(new Dimension(100, 30));

        JPanel pathRow = new JPanel(new BorderLayout(8, 0));
        pathRow.setOpaque(false);
        pathRow.add(locField, BorderLayout.CENTER);
        pathRow.add(browseBtn, BorderLayout.EAST);

        // Reset All Data section
        resetLbl = new JLabel("Reset Application Data:");
        resetLbl.setFont(AppTheme.FONT_BOLD_SMALL);
        resetLbl.setForeground(theme.textMuted);

        resetDesc = new JLabel("<html>This will delete all student records and initialize a fresh dataset. Subjects catalog will be kept. <b>This action cannot be undone.</b></html>");
        resetDesc.setFont(AppTheme.FONT_SMALL);
        resetDesc.setForeground(theme.textMuted);

        resetBtn = btn("Reset All Data", theme.danger, e -> {
            int ok = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to reset all application data?\n"
                + "This will delete all student records. This cannot be undone.",
                "Reset Application Data",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok == JOptionPane.YES_OPTION) {
                try {
                    service.resetAllData();
                    subjectsChanged = true;
                    JOptionPane.showMessageDialog(this, "All student data has been reset successfully.", "Reset Data", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Failed to reset data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        resetBtn.setPreferredSize(new Dimension(150, 34));

        center.add(autoBackupChk);
        center.add(javax.swing.Box.createVerticalStrut(14));
        center.add(locLbl);
        center.add(javax.swing.Box.createVerticalStrut(6));
        center.add(pathRow);
        center.add(javax.swing.Box.createVerticalStrut(20));
        center.add(resetLbl);
        center.add(javax.swing.Box.createVerticalStrut(4));
        center.add(resetDesc);
        center.add(javax.swing.Box.createVerticalStrut(8));
        center.add(resetBtn);

        page.add(center, BorderLayout.CENTER);
        return page;
    }

    private JPanel infoPage(String title, String subtitle, String bodyHtml, JPanel actions) {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(4, 8, 4, 4));
        page.add(sectionHeader(title, subtitle), BorderLayout.NORTH);

        JLabel body = new JLabel("<html><body style='width:420px;line-height:1.45;'>" + bodyHtml + "</body></html>");
        body.setFont(AppTheme.FONT_BODY);
        body.setForeground(theme.text);
        page.add(body, BorderLayout.CENTER);
        if (actions != null) {
            page.add(actions, BorderLayout.SOUTH);
        }
        return page;
    }

    private JPanel sectionHeader(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(AppTheme.FONT_SECTION);
        t.setForeground(theme.text);
        JLabel s = new JLabel("<html>" + subtitle + "</html>");
        s.setFont(AppTheme.FONT_SMALL);
        s.setForeground(theme.textMuted);
        p.add(t, BorderLayout.NORTH);
        p.add(s, BorderLayout.CENTER);
        return p;
    }

    private JPanel actionRow(RoundedButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        for (RoundedButton b : buttons) row.add(b);
        return row;
    }

    private RoundedButton btn(String text, Color bg, java.awt.event.ActionListener al) {
        RoundedButton b = new RoundedButton(text, bg, Color.WHITE);
        b.setPreferredSize(new Dimension(150, 34));
        b.addActionListener(al);
        return b;
    }

    private void applyTheme() {
        getContentPane().setBackground(theme.card);
        cardHost.setBackground(theme.card);
        nav.setBackground(theme.fieldBg);
        nav.setForeground(theme.text);
        nav.setSelectionBackground(theme.selection);
        nav.setSelectionForeground(theme.text);
        subjectPanel.applyTheme();
        
        if (autoBackupChk != null) {
            autoBackupChk.setForeground(theme.text);
        }
        if (locField != null) {
            locField.setBackground(theme.fieldBg);
            locField.setForeground(theme.text);
            locField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border),
                new EmptyBorder(4, 8, 4, 8)
            ));
        }
        if (locLbl != null) {
            locLbl.setForeground(theme.textMuted);
        }
        if (resetLbl != null) {
            resetLbl.setForeground(theme.textMuted);
        }
        if (resetDesc != null) {
            resetDesc.setForeground(theme.textMuted);
        }
        if (resetBtn != null) {
            resetBtn.setColors(theme.danger);
        }
        if (browseBtn != null) {
            browseBtn.setColors(theme.neutral);
        }
        
        repaint();
    }
}
