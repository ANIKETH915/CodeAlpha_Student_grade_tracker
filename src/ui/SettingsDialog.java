package ui;

import service.StudentService;
import util.Constants;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;

/**
 * Settings hub — General, Subjects, Theme, Database, Import/Export, About.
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
            "General", "Subject Management", "Theme", "Database", "Import / Export", "About"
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
                applyTheme();
                subjectPanel.applyTheme();
            }))
        ), "Theme");

        cardHost.add(infoPage(
            "Database",
            "MySQL connection details (read-only reference).",
            "Host: " + db.DatabaseConnection.getHost() + ":" + db.DatabaseConnection.getPort() + "<br/>"
                + "Database: " + db.DatabaseConnection.getDbName() + "<br/>"
                + "User: " + db.DatabaseConnection.getUser() + "<br/><br/>"
                + "Credentials are loaded dynamically from database.properties in the project root. "
                + "Ensure MySQL is running before launching the app.",
            null
        ), "Database");

        cardHost.add(infoPage(
            "Import / Export",
            "Move student data between files and the database.",
            "Export creates a CSV with current students and subject marks. "
                + "Import loads CSV rows into the database (existing IDs can be skipped). "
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
                + Constants.APP_FOOTER,
            null
        ), "About");

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        RoundedButton close = btn("Close", theme.primary, e -> {
            subjectsChanged = subjectPanel.isSaved();
            dispose();
        });
        footer.add(close);

        root.add(navScroll, BorderLayout.WEST);
        root.add(cardHost, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
        cards.show(cardHost, "General");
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
        repaint();
    }
}
