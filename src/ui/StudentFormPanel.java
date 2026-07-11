package ui;

import model.Student;
import util.Constants;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Left sidebar — student entry form and action buttons.
 */
public class StudentFormPanel extends JPanel {

    public interface FormListener {
        void onAdd(String id, String name, String[] marks);
        void onUpdate(String id, String name, String[] marks);
        void onDelete();
        void onClear();
        void onSort(String option);
        void onSave();
        void onLoad();
        void onExport();
        void onImport();
        void onBackup();
        void onPrint();
        void onPdf();
        void onExit();
        void onResetFilters();
    }

    private final AppTheme theme;
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField[] markFields = new JTextField[Constants.SUBJECT_COUNT];
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[]{
        "Name", "Percentage", "Average", "Highest Marks", "Lowest Marks"
    });
    private final List<RoundedButton> buttons = new ArrayList<>();
    private final List<JTextField> fields = new ArrayList<>();
    private FormListener listener;
    private String selectedId;

    public StudentFormPanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(true);
        setPreferredSize(new Dimension(310, 0));
        setLayout(new BorderLayout(0, 8));
        putClientProperty("cardTitle", "Student Form");
        build();
    }

    public void setFormListener(FormListener listener) {
        this.listener = listener;
    }

    public String getSelectedId() {
        return selectedId;
    }

    public void setSelectedId(String id) {
        this.selectedId = id;
    }

    public String getSortOption() {
        return (String) sortCombo.getSelectedItem();
    }

    public void loadStudent(Student s) {
        if (s == null) {
            return;
        }
        selectedId = s.getStudentId();
        idField.setText(s.getStudentId());
        nameField.setText(s.getStudentName());
        for (int i = 0; i < Constants.SUBJECT_COUNT; i++) {
            double m = s.getMark(i);
            markFields[i].setText(m == Math.rint(m) ? String.format("%.0f", m) : String.format("%.2f", m));
        }
    }

    public void clearForm() {
        selectedId = null;
        idField.setText("");
        nameField.setText("");
        for (JTextField f : markFields) {
            f.setText("");
        }
        idField.requestFocusInWindow();
    }

    public void applyTheme() {
        setBackground(theme.card);
        UiCards.styleCard(this, theme);
        for (JTextField f : fields) {
            f.setBackground(theme.fieldBg);
            f.setForeground(theme.text);
            f.setCaretColor(theme.text);
            f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border, 1, true),
                new EmptyBorder(6, 10, 6, 10)));
        }
        for (RoundedButton b : buttons) {
            Object role = b.getClientProperty("role");
            if (role == null) continue;
            switch (role.toString()) {
                case "success" -> b.setColors(theme.success);
                case "accent" -> b.setColors(theme.accent);
                case "danger" -> b.setColors(theme.danger);
                case "warning" -> b.setColors(theme.warning);
                case "purple" -> b.setColors(theme.purple);
                case "primary" -> b.setColors(theme.primary);
                case "primaryDark" -> b.setColors(theme.primaryDark);
                default -> { }
            }
        }
    }

    private void build() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 2, 3, 2);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.gridx = 0;
        int row = 0;

        styleField(idField);
        styleField(nameField);
        gbc.gridy = row++; form.add(label("Student ID *"), gbc);
        gbc.gridy = row++; form.add(idField, gbc);
        gbc.gridy = row++; form.add(label("Full Name *"), gbc);
        gbc.gridy = row++; form.add(nameField, gbc);

        for (int i = 0; i < Constants.SUBJECT_COUNT; i++) {
            markFields[i] = new JTextField();
            styleField(markFields[i]);
            markFields[i].setToolTipText(Constants.SUBJECT_NAMES[i] + " (0-100)");
            gbc.gridy = row++;
            form.add(label(Constants.SUBJECT_ICONS[i] + "  " + Constants.SUBJECT_NAMES[i] + " *"), gbc);
            gbc.gridy = row++;
            form.add(markFields[i], gbc);
        }

        JPanel buttonsPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        buttonsPanel.setOpaque(false);
        buttonsPanel.setBorder(new EmptyBorder(6, 0, 0, 0));

        addBtn(buttonsPanel, "Add", theme.success, "success",
            e -> fire(l -> l.onAdd(idField.getText(), nameField.getText(), readMarks())));
        addBtn(buttonsPanel, "Update", theme.accent, "accent",
            e -> fire(l -> l.onUpdate(idField.getText(), nameField.getText(), readMarks())));
        addBtn(buttonsPanel, "Delete", theme.danger, "danger", e -> fire(FormListener::onDelete));
        addBtn(buttonsPanel, "Clear", new Color(96, 125, 139), "muted", e -> fire(FormListener::onClear));
        sortCombo.setFont(AppTheme.FONT_SMALL);
        sortCombo.setToolTipText("Sort option");
        buttonsPanel.add(sortCombo);
        addBtn(buttonsPanel, "Sort", theme.warning, "warning",
            e -> fire(l -> l.onSort(getSortOption())));
        addBtn(buttonsPanel, "Save", theme.purple, "purple", e -> fire(FormListener::onSave));
        addBtn(buttonsPanel, "Load", theme.primary, "primary", e -> fire(FormListener::onLoad));
        addBtn(buttonsPanel, "Export", new Color(0, 151, 167), "teal", e -> fire(FormListener::onExport));
        addBtn(buttonsPanel, "Import", new Color(0, 121, 107), "teal", e -> fire(FormListener::onImport));
        addBtn(buttonsPanel, "Backup", new Color(69, 90, 100), "muted", e -> fire(FormListener::onBackup));
        addBtn(buttonsPanel, "Print", new Color(81, 45, 168), "purple", e -> fire(FormListener::onPrint));
        addBtn(buttonsPanel, "PDF", theme.purple, "purple", e -> fire(FormListener::onPdf));
        addBtn(buttonsPanel, "Reset", new Color(96, 125, 139), "muted", e -> fire(FormListener::onResetFilters));
        addBtn(buttonsPanel, "Exit", theme.primaryDark, "primaryDark", e -> fire(FormListener::onExit));

        JPanel wrap = new JPanel(new BorderLayout(0, 8));
        wrap.setOpaque(false);
        wrap.add(form, BorderLayout.NORTH);
        wrap.add(buttonsPanel, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(wrap);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        add(scroll, BorderLayout.CENTER);
    }

    private String[] readMarks() {
        String[] raw = new String[Constants.SUBJECT_COUNT];
        for (int i = 0; i < Constants.SUBJECT_COUNT; i++) {
            raw[i] = markFields[i].getText();
        }
        return raw;
    }

    private void fire(Consumer<FormListener> action) {
        if (listener != null) {
            action.accept(listener);
        }
    }

    private void addBtn(JPanel parent, String text, Color bg, String role,
                        java.awt.event.ActionListener al) {
        RoundedButton btn = new RoundedButton(text, bg, Color.WHITE);
        btn.putClientProperty("role", role);
        btn.setToolTipText(text);
        btn.addActionListener(al);
        buttons.add(btn);
        parent.add(btn);
    }

    private void styleField(JTextField f) {
        f.setFont(AppTheme.FONT_BODY);
        f.setPreferredSize(new Dimension(100, 32));
        fields.add(f);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_BOLD_SMALL);
        l.setForeground(theme.textMuted);
        return l;
    }
}
