package ui;

import model.Subject;
import service.SubjectService;
import util.InputValidator;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable subject management UI (used by Settings and standalone dialog).
 */
@SuppressWarnings({"serial", "this-escape"})
public class SubjectManagementPanel extends JPanel {

    private final AppTheme theme;
    private final SubjectService subjectService;
    private final DefaultListModel<Subject> model = new DefaultListModel<>();
    private final JList<Subject> list = new JList<>(model);
    private final JTextField nameField = new JTextField(18);
    private boolean saved;

    public SubjectManagementPanel(AppTheme theme, SubjectService subjectService) {
        this.theme = theme;
        this.subjectService = subjectService;
        setOpaque(false);
        setLayout(new BorderLayout(12, 12));
        build();
        reload();
        applyTheme();
    }

    public boolean isSaved() {
        return saved;
    }

    public void reload() {
        saved = false;
        model.clear();
        for (Subject s : subjectService.getSubjects()) {
            model.addElement(s.copy());
        }
        if (!model.isEmpty()) {
            list.setSelectedIndex(0);
        }
    }

    public void applyTheme() {
        list.setBackground(theme.fieldBg);
        list.setForeground(theme.text);
        list.setSelectionBackground(theme.selection);
        list.setSelectionForeground(theme.text);
        list.setBorder(BorderFactory.createLineBorder(theme.border));
        nameField.setBackground(theme.fieldBg);
        nameField.setForeground(theme.text);
        nameField.setCaretColor(theme.text);
        nameField.setBorder(BorderFactory.createCompoundBorder(
            new UiCards.RoundedLineBorder(theme.border, 8),
            new EmptyBorder(6, 10, 6, 10)));
    }

    private void build() {
        JLabel hint = new JLabel(
            "<html>Add, rename, delete, or reorder subjects. Click <b>Save Changes</b> to apply.<br/>"
                + "Form fields, details, analytics, and grades update automatically.</html>");
        hint.setFont(AppTheme.FONT_SMALL);
        hint.setForeground(theme.textMuted);

        list.setFont(AppTheme.FONT_BODY);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(32);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Subject s = list.getSelectedValue();
                nameField.setText(s == null ? "" : s.getSubjectName());
            }
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);

        JPanel editor = new JPanel(new BorderLayout(8, 8));
        editor.setOpaque(false);
        JLabel nameLbl = new JLabel("Subject Name");
        nameLbl.setFont(AppTheme.FONT_LABEL);
        nameField.setFont(AppTheme.FONT_BODY);
        nameField.setPreferredSize(new Dimension(180, 34));
        editor.add(nameLbl, BorderLayout.NORTH);
        editor.add(nameField, BorderLayout.CENTER);

        JPanel sideBtns = new JPanel(new java.awt.GridLayout(0, 1, 0, 8));
        sideBtns.setOpaque(false);
        sideBtns.add(actionBtn("Add Subject", theme.success, e -> addSubject()));
        sideBtns.add(actionBtn("Rename", theme.primary, e -> renameSubject()));
        sideBtns.add(actionBtn("Delete", theme.danger, e -> deleteSubject()));
        sideBtns.add(actionBtn("Move Up", theme.neutral, e -> move(-1)));
        sideBtns.add(actionBtn("Move Down", theme.neutral, e -> move(1)));

        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.setOpaque(false);
        center.add(scroll, BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(0, 12));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(150, 0));
        right.add(editor, BorderLayout.NORTH);
        right.add(sideBtns, BorderLayout.CENTER);
        center.add(right, BorderLayout.EAST);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        footer.add(actionBtn("Save Changes", theme.success, e -> saveChanges()));

        add(hint, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private RoundedButton actionBtn(String text, Color bg, java.awt.event.ActionListener al) {
        RoundedButton b = new RoundedButton(text, bg, Color.WHITE);
        b.setPreferredSize(new Dimension(130, 34));
        b.addActionListener(al);
        return b;
    }

    private void addSubject() {
        String name = nameField.getText().trim();
        try {
            InputValidator.validateSubjectName(name);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }
        for (int i = 0; i < model.size(); i++) {
            if (model.get(i).getSubjectName().equalsIgnoreCase(name)) {
                showError("Subject already exists: " + name);
                return;
            }
        }
        model.addElement(new Subject(0, name, model.size() + 1));
        list.setSelectedIndex(model.size() - 1);
        nameField.setText("");
        nameField.requestFocusInWindow();
    }

    private void renameSubject() {
        int idx = list.getSelectedIndex();
        if (idx < 0) {
            showError("Select a subject to rename.");
            return;
        }
        String name = nameField.getText().trim();
        try {
            InputValidator.validateSubjectName(name);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }
        for (int i = 0; i < model.size(); i++) {
            if (i != idx && model.get(i).getSubjectName().equalsIgnoreCase(name)) {
                showError("Subject already exists: " + name);
                return;
            }
        }
        Subject s = model.get(idx);
        s.setSubjectName(name);
        model.set(idx, s);
        list.repaint();
    }

    private void deleteSubject() {
        int idx = list.getSelectedIndex();
        if (idx < 0) {
            showError("Select a subject to delete.");
            return;
        }
        if (model.size() <= 1) {
            showError("At least one subject is required.");
            return;
        }
        Subject s = model.get(idx);
        int ok = JOptionPane.showConfirmDialog(parentWindow(),
            "Delete subject \"" + s.getSubjectName() + "\"?\n"
                + "Existing marks for this subject will be removed and grades recalculated.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        model.remove(idx);
        if (!model.isEmpty()) {
            list.setSelectedIndex(Math.min(idx, model.size() - 1));
        } else {
            nameField.setText("");
        }
    }

    private void move(int delta) {
        int idx = list.getSelectedIndex();
        if (idx < 0) return;
        int target = idx + delta;
        if (target < 0 || target >= model.size()) return;
        Subject a = model.get(idx);
        Subject b = model.get(target);
        model.set(idx, b);
        model.set(target, a);
        list.setSelectedIndex(target);
    }

    private void saveChanges() {
        if (model.isEmpty()) {
            showError("At least one subject is required.");
            return;
        }
        List<Subject> drafts = new ArrayList<>();
        for (int i = 0; i < model.size(); i++) {
            Subject s = model.get(i).copy();
            s.setDisplayOrder(i + 1);
            drafts.add(s);
        }
        try {
            subjectService.saveSubjects(drafts);
            saved = true;
            JOptionPane.showMessageDialog(parentWindow(), "Subjects saved successfully.",
                "Success", JOptionPane.INFORMATION_MESSAGE);
            reload();
            saved = true;
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private Window parentWindow() {
        return SwingUtilities.getWindowAncestor(this);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(parentWindow(), msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
