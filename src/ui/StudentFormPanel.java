package ui;

import model.Student;
import model.Subject;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Left panel — student form with dynamically generated subject fields.
 */
@SuppressWarnings({"serial", "this-escape"})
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
    private final UiCards.ShadowCard card;
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final List<JTextField> markFields = new ArrayList<>();
    private final List<JLabel> markLabels = new ArrayList<>();
    private final List<RoundedButton> buttons = new ArrayList<>();
    private final List<JTextField> fields = new ArrayList<>();
    private final List<JLabel> labels = new ArrayList<>();
    private JPanel marksContainer;
    private JLabel titleLabel;
    private JLabel infoHeading;
    private JLabel marksHeading;
    private FormListener listener;
    private String selectedId;
    private String sortOption = "Name";
    private List<Subject> subjects = List.of();

    public StudentFormPanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(false);
        setPreferredSize(new Dimension(280, 0));
        setMinimumSize(new Dimension(220, 120));
        setLayout(new BorderLayout());
        card = UiCards.createCard(theme);
        add(card, BorderLayout.CENTER);
        buildShell();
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
        return sortOption;
    }

    public void setSortOption(String option) {
        if (option != null) this.sortOption = option;
    }

    /** Rebuild mark fields from the current subject catalog. */
    public void setSubjects(List<Subject> subjects) {
        this.subjects = subjects == null ? List.of() : List.copyOf(subjects);
        rebuildMarkFields();
        clearForm();
        applyTheme();
    }

    public void loadStudent(Student s) {
        if (s == null) return;
        selectedId = s.getStudentId();
        idField.setText(s.getStudentId());
        nameField.setText(s.getStudentName());
        double[] marks = s.getMarks();
        for (int i = 0; i < markFields.size(); i++) {
            double m = i < marks.length ? marks[i] : 0;
            markFields.get(i).setText(m == Math.rint(m) ? String.format("%.0f", m) : String.format("%.2f", m));
        }
    }

    public void clearForm() {
        selectedId = null;
        try {
            idField.setText(new service.StudentService().getNextStudentId());
        } catch (Exception ex) {
            idField.setText("");
        }
        nameField.setText("");
        for (JTextField f : markFields) f.setText("");
        idField.requestFocusInWindow();
    }

    public void applyTheme() {
        UiCards.styleCard(card, theme);
        if (titleLabel != null) titleLabel.setForeground(theme.text);
        if (infoHeading != null) infoHeading.setForeground(theme.text);
        if (marksHeading != null) marksHeading.setForeground(theme.text);
        for (JLabel l : labels) l.setForeground(theme.textMuted);
        for (JLabel l : markLabels) l.setForeground(theme.textMuted);
        for (JTextField f : fields) UiCards.styleField(f, theme);
        for (JTextField f : markFields) UiCards.styleField(f, theme);
        for (RoundedButton b : buttons) {
            Object role = b.getClientProperty("role");
            if (role == null) continue;
            switch (role.toString()) {
                case "success" -> b.setColors(theme.success);
                case "primary" -> b.setColors(theme.primary);
                case "danger" -> b.setColors(theme.danger);
                case "neutral" -> b.setColors(theme.neutral);
                default -> { }
            }
        }
    }

    private void buildShell() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(6, 10, 4, 10));

        JPanel header = row();
        JLabel icon = new JLabel("\uD83D\uDC64");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        titleLabel = new JLabel("Student Form");
        titleLabel.setFont(AppTheme.FONT_SECTION);
        header.add(icon);
        header.add(titleLabel);
        content.add(header);
        content.add(Box.createVerticalStrut(14));

        infoHeading = section("Student Information");
        content.add(infoHeading);
        content.add(Box.createVerticalStrut(8));
        content.add(fieldBlock("Student ID", idField));
        content.add(Box.createVerticalStrut(8));
        content.add(fieldBlock("Full Name", nameField));
        content.add(Box.createVerticalStrut(14));

        marksHeading = section("Marks (Out of 100)");
        content.add(marksHeading);
        content.add(Box.createVerticalStrut(8));

        marksContainer = new JPanel();
        marksContainer.setOpaque(false);
        marksContainer.setLayout(new BoxLayout(marksContainer, BoxLayout.Y_AXIS));
        marksContainer.setAlignmentX(LEFT_ALIGNMENT);
        content.add(marksContainer);
        content.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        // Keep action buttons always visible below the scroll area
        JPanel actions = new JPanel(new GridLayout(2, 2, 10, 10));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(10, 10, 10, 10));
        addBtn(actions, "Save", theme.success, "success", "Save a new student record.",
            e -> fire(l -> l.onAdd(idField.getText(), nameField.getText(), readMarks())));
        addBtn(actions, "Update", theme.primary, "primary", "Update selected student.",
            e -> fire(l -> l.onUpdate(idField.getText(), nameField.getText(), readMarks())));
        addBtn(actions, "Delete", theme.danger, "danger", "Delete selected student.",
            e -> fire(FormListener::onDelete));
        addBtn(actions, "Clear", theme.neutral, "neutral", "Clear the form fields.",
            e -> fire(FormListener::onClear));

        card.add(scroll, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
    }

    private void rebuildMarkFields() {
        marksContainer.removeAll();
        markFields.clear();
        markLabels.clear();
        for (Subject subject : subjects) {
            JTextField field = new JTextField();
            field.setToolTipText(subject.getSubjectName() + " (0–100)");
            field.setFont(AppTheme.FONT_BODY);
            field.setPreferredSize(new Dimension(100, 34));
            field.setMaximumSize(new Dimension(400, 34));
            markFields.add(field);

            JPanel block = new JPanel(new BorderLayout(0, 4));
            block.setOpaque(false);
            block.setAlignmentX(LEFT_ALIGNMENT);
            block.setMaximumSize(new Dimension(400, 58));
            JLabel label = new JLabel(subject.getSubjectName());
            label.setFont(AppTheme.FONT_LABEL);
            label.setForeground(theme.textMuted);
            markLabels.add(label);
            block.add(label, BorderLayout.NORTH);
            block.add(field, BorderLayout.CENTER);
            marksContainer.add(block);
            marksContainer.add(Box.createVerticalStrut(6));
        }
        if (subjects.isEmpty()) {
            JLabel empty = new JLabel("No subjects configured. Open Settings to add subjects.");
            empty.setFont(AppTheme.FONT_SMALL);
            empty.setForeground(theme.textMuted);
            empty.setAlignmentX(LEFT_ALIGNMENT);
            marksContainer.add(empty);
        }
        marksContainer.revalidate();
        marksContainer.repaint();
    }

    private JPanel row() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(400, 28));
        return p;
    }

    private JLabel section(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_BOLD_SMALL);
        l.setForeground(theme.text);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setMaximumSize(new Dimension(400, 20));
        return l;
    }

    private JPanel fieldBlock(String labelText, JTextField field) {
        return fieldBlock(labelText, field, true);
    }

    private JPanel fieldBlock(String labelText, JTextField field, boolean required) {
        JPanel block = new JPanel(new BorderLayout(0, 4));
        block.setOpaque(false);
        block.setAlignmentX(LEFT_ALIGNMENT);
        block.setMaximumSize(new Dimension(400, 58));
        JLabel label = new JLabel(required ? "<html>" + labelText + " <font color='#EF4444'>*</font></html>" : labelText);
        label.setFont(AppTheme.FONT_LABEL);
        label.setForeground(theme.textMuted);
        labels.add(label);
        field.setFont(AppTheme.FONT_BODY);
        field.setPreferredSize(new Dimension(100, 34));
        field.setMaximumSize(new Dimension(400, 34));
        fields.add(field);
        block.add(label, BorderLayout.NORTH);
        block.add(field, BorderLayout.CENTER);
        return block;
    }

    private String[] readMarks() {
        String[] raw = new String[markFields.size()];
        for (int i = 0; i < markFields.size(); i++) {
            raw[i] = markFields.get(i).getText();
        }
        return raw;
    }

    private void fire(Consumer<FormListener> action) {
        if (listener != null) action.accept(listener);
    }

    private void addBtn(JPanel parent, String text, Color bg, String role, String tip,
                        java.awt.event.ActionListener al) {
        RoundedButton btn = new RoundedButton(text, bg, Color.WHITE);
        btn.putClientProperty("role", role);
        btn.setToolTipText(tip);
        btn.setPreferredSize(new Dimension(120, 38));
        btn.addActionListener(al);
        buttons.add(btn);
        parent.add(btn);
    }
}
