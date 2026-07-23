package ui;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;

/**
 * Purpose: Shared dialog helpers and UI dialog implementations.
 * Responsibilities: Bind escape key to close dialogs, host HelpDialog and WelcomeDialog.
 * Author: Academic Performance Management System
 */
public final class DialogSupport {

    private DialogSupport() {
    }

    /**
     * Binds the Escape key to close the given JDialog.
     */
    public static void bindEscapeToClose(JDialog dialog) {
        JRootPane root = dialog.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        root.getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
                dialog.dispose();
            }
        });
    }

    /**
     * Beginner-friendly user guide dialog.
     */
    @SuppressWarnings({"serial", "this-escape"})
    public static class HelpDialog extends JDialog {

        private final AppTheme theme;

        public HelpDialog(Frame owner, AppTheme theme) {
            super(owner, "Help — Student Grade Tracker", true);
            this.theme = theme;
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setMinimumSize(new Dimension(620, 520));
            setLocationRelativeTo(owner);
            build();
            DialogSupport.bindEscapeToClose(this);
            applyTheme();
            pack();
            setSize(640, 560);
        }

        private void build() {
            JPanel root = new JPanel(new BorderLayout(0, 12));
            root.setBorder(new EmptyBorder(16, 18, 14, 18));

            JEditorPane pane = new JEditorPane("text/html", helpHtml());
            pane.setEditable(false);
            pane.setOpaque(true);
            pane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
            pane.setFont(AppTheme.FONT_BODY);
            pane.setCaretPosition(0);

            JScrollPane scroll = new JScrollPane(pane);
            scroll.setBorder(javax.swing.BorderFactory.createLineBorder(theme.border));
            scroll.getVerticalScrollBar().setUnitIncrement(16);

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            footer.setOpaque(false);
            RoundedButton close = new RoundedButton("Close", theme.primary, Color.WHITE);
            close.setPreferredSize(new Dimension(100, 34));
            close.setToolTipText("Close (Esc)");
            close.addActionListener(e -> dispose());
            footer.add(close);

            root.add(scroll, BorderLayout.CENTER);
            root.add(footer, BorderLayout.SOUTH);
            setContentPane(root);
        }

        private void applyTheme() {
            getContentPane().setBackground(theme.card);
        }

        private String helpHtml() {
            String text = String.format("%06X", theme.text.getRGB() & 0xFFFFFF);
            String muted = String.format("%06X", theme.textMuted.getRGB() & 0xFFFFFF);
            String primary = String.format("%06X", theme.primary.getRGB() & 0xFFFFFF);
            return """
                <html><body style='font-family:Segoe UI,sans-serif;font-size:13px;color:#%s;padding:8px 12px;'>
                <h2 style='color:#%s;margin-top:4px;'>Welcome to Student Grade Tracker</h2>
                <p style='color:#%s;'>This application helps manage student records, grades and analytics.</p>

                <h3 style='color:#%s;'>Getting Started</h3>
                <ol>
                  <li>Enter Student ID.</li>
                  <li>Enter Student Name.</li>
                  <li>Enter marks for every subject.</li>
                  <li>Click <b>Save</b>.</li>
                  <li>Select any student from the table.</li>
                  <li>View complete analytics below and on the right.</li>
                </ol>

                <h3 style='color:#%s;'>Managing Subjects</h3>
                <p>Open <b>Settings</b> and choose <b>Subject Management</b>.</p>
                <p>You can:</p>
                <ul>
                  <li>Add Subject</li>
                  <li>Rename Subject</li>
                  <li>Delete Subject</li>
                  <li>Reorder Subjects</li>
                </ul>
                <p>After saving, the Student Form, Student Details, Student Records,
                Analytics, Progress Bars, and Calculations update automatically.</p>

                <h3 style='color:#%s;'>Searching</h3>
                <p>Use the top search box to filter instantly by:</p>
                <ul>
                  <li>Student ID</li>
                  <li>Student Name</li>
                  <li>Grade (for example: A+, B, or F)</li>
                </ul>
                <p>Combine search with the Grade and Status filters for precise results.
                Double-click a table row to open Student Details. Right-click for View, Update, Delete, or copy actions.</p>

                <h3 style='color:#%s;'>Import / Export</h3>
                <p>Use the footer buttons or <b>Settings → Import / Export</b> to move CSV data in and out.</p>

                <h3 style='color:#%s;'>Keyboard Shortcuts</h3>
                <ul>
                  <li><b>Ctrl + S</b> — Save CSV</li>
                  <li><b>Ctrl + F</b> — Focus Search</li>
                  <li><b>F5</b> — Refresh</li>
                  <li><b>Delete</b> — Delete selected student</li>
                  <li><b>Esc</b> — Close Dialog</li>
                </ul>

                <h3 style='color:#%s;'>FAQ</h3>
                <p><b>How do I add a new subject?</b><br/>
                Settings → Subject Management → enter a name → Add Subject → Save Changes.</p>
                <p><b>How do I rename a subject?</b><br/>
                Select it in Subject Management, edit the name, click Rename, then Save Changes.</p>
                <p><b>How do I delete a subject?</b><br/>
                Select it, click Delete, confirm, then Save Changes. Related marks are removed and grades recalculate.</p>
                <p><b>How do I update marks?</b><br/>
                Select a student in the table (or Students list), edit marks in the form, then click Update.</p>
                <p><b>Where is Recent Students?</b><br/>
                Above Student Details. Click any recent name to reload that student instantly.</p>
                <p><b>How do I export data?</b><br/>
                Click Export Data in the footer, or use Settings → Import / Export.</p>
                </body></html>
                """.formatted(text, primary, muted, primary, primary, primary, primary, primary, primary);
        }
    }

    /**
     * First-run welcome dialog.
     */
    @SuppressWarnings({"serial", "this-escape"})
    public static class WelcomeDialog extends JDialog {

        public enum Choice { START, HELP }

        private final AppTheme theme;
        private final JCheckBox dontShow = new JCheckBox("Don't show again");
        private Choice choice = Choice.START;

        public WelcomeDialog(Frame owner, AppTheme theme) {
            super(owner, "Welcome to Student Grade Tracker", true);
            this.theme = theme;
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setMinimumSize(new Dimension(460, 280));
            setResizable(false);
            setLocationRelativeTo(owner);
            build();
            DialogSupport.bindEscapeToClose(this);
            applyTheme();
            pack();
        }

        public Choice getChoice() {
            return choice;
        }

        public boolean isDontShowAgain() {
            return dontShow.isSelected();
        }

        private void build() {
            JPanel root = new JPanel(new BorderLayout(0, 16));
            root.setBorder(new EmptyBorder(22, 24, 18, 24));

            JLabel title = new JLabel("Welcome!");
            title.setFont(new Font("Segoe UI", Font.BOLD, 22));

            JLabel message = new JLabel(
                "<html><body style='width:360px;line-height:1.45;'>"
                    + "This application helps you manage student records and subject performance."
                    + "<br/><br/>Use the Student Form to add records, then select a student to view details and analytics."
                    + "</body></html>");
            message.setFont(AppTheme.FONT_BODY);

            dontShow.setFont(AppTheme.FONT_SMALL);
            dontShow.setOpaque(false);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.setOpaque(false);
            RoundedButton help = new RoundedButton("View Help Guide", theme.neutral, Color.WHITE);
            help.setPreferredSize(new Dimension(150, 36));
            help.addActionListener(e -> {
                choice = Choice.HELP;
                dispose();
            });
            RoundedButton start = new RoundedButton("Start Using", theme.success, Color.WHITE);
            start.setPreferredSize(new Dimension(130, 36));
            start.addActionListener(e -> {
                choice = Choice.START;
                dispose();
            });
            buttons.add(help);
            buttons.add(start);

            JPanel south = new JPanel(new BorderLayout());
            south.setOpaque(false);
            south.add(dontShow, BorderLayout.WEST);
            south.add(buttons, BorderLayout.EAST);

            JPanel north = new JPanel(new GridLayout(2, 1, 0, 10));
            north.setOpaque(false);
            north.add(title);
            north.add(message);

            root.add(north, BorderLayout.CENTER);
            root.add(south, BorderLayout.SOUTH);
            setContentPane(root);
            getRootPane().setDefaultButton(start);
        }

        private void applyTheme() {
            getContentPane().setBackground(theme.card);
            dontShow.setForeground(theme.textMuted);
        }
    }
}
