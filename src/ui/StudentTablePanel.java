package ui;

import model.Student;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Center panel — student records table, quick list, and context actions.
 */
@SuppressWarnings({"serial", "this-escape"})
public class StudentTablePanel extends JPanel {

    public interface RowActionListener {
        void onView(Student student);
        void onUpdate(Student student);
        void onDelete(Student student);
    }

    private final AppTheme theme;
    private final UiCards.ShadowCard card;
    private final StudentTableModel model = new StudentTableModel();
    private final JTable table = new JTable(model);
    private final JLabel countLabel = new JLabel("0 students");
    private final JLabel titleLabel = new JLabel("Student Records");
    private final JScrollPane tableScroll;
    private final JPanel tableHost;
    private final JPanel emptyPanel;
    private final JLabel tipLabel = new JLabel(
        "Double-click to open details  ·  Right-click for actions  ·  Ctrl+S Save  ·  F5 Refresh");
    private final CardLayout tableCards = new CardLayout();
    private int hoverRow = -1;
    private Consumer<Student> selectionListener;
    private RowActionListener rowActionListener;
    private List<Student> currentStudents = List.of();

    public StudentTablePanel(AppTheme theme) {
        this.theme = theme;
        setOpaque(false);
        setLayout(new BorderLayout());
        setMinimumSize(new Dimension(320, 160));
        card = UiCards.createCard(theme);
        card.putClientProperty("cardTitle", "Student Records");
        add(card, BorderLayout.CENTER);
        emptyPanel = createEmptyPanel();
        tableHost = new JPanel(tableCards);
        tableHost.setOpaque(false);
        tableScroll = build();
    }

    public void setSelectionListener(Consumer<Student> listener) {
        this.selectionListener = listener;
    }

    public void setRowActionListener(RowActionListener listener) {
        this.rowActionListener = listener;
    }

    public void setStudents(List<Student> students, int totalCount) {
        currentStudents = students == null ? List.of() : List.copyOf(students);
        model.setStudents(currentStudents);
        countLabel.setText(currentStudents.size() + " of " + totalCount + " students");
        boolean empty = currentStudents.isEmpty();
        tableCards.show(tableHost, empty ? "empty" : "table");
    }

    public void clearSelection() {
        table.clearSelection();
        hoverRow = -1;
    }

    /** Select and scroll to a student by ID; fires selection listener. */
    public boolean selectStudentById(String studentId) {
        if (studentId == null) return false;
        for (int i = 0; i < model.getRowCount(); i++) {
            Student s = model.getStudentAt(i);
            if (s != null && studentId.equals(s.getStudentId())) {
                table.setRowSelectionInterval(i, i);
                table.scrollRectToVisible(table.getCellRect(i, 0, true));
                return true;
            }
        }
        return false;
    }

    public Student getSelectedStudent() {
        int row = table.getSelectedRow();
        return row >= 0 ? model.getStudentAt(row) : null;
    }

    public void applyTheme() {
        UiCards.styleCard(card, theme);
        titleLabel.setForeground(theme.text);
        tipLabel.setForeground(theme.textMuted);
        table.setBackground(theme.card);
        table.setForeground(theme.text);
        table.setSelectionBackground(theme.selection);
        table.setSelectionForeground(theme.text);
        JTableHeader th = table.getTableHeader();
        th.setBackground(theme.primary);
        th.setForeground(Color.WHITE);
        th.setFont(AppTheme.FONT_BOLD_SMALL);
        countLabel.setForeground(theme.textMuted);
        tableScroll.setBorder(BorderFactory.createLineBorder(theme.border, 1, true));
        tableScroll.getViewport().setBackground(theme.card);
        emptyPanel.setBackground(theme.card);
        emptyPanel.setBorder(BorderFactory.createLineBorder(theme.border, 1, true));
        for (Component c : emptyPanel.getComponents()) {
            if (c instanceof JLabel l) l.setForeground(theme.textMuted);
        }
        table.repaint();
    }

    private JScrollPane build() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 4, 6, 4));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel icon = new JLabel("📋");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        titleLabel.setFont(AppTheme.FONT_SECTION);
        left.add(icon);
        left.add(titleLabel);

        countLabel.setFont(AppTheme.FONT_SMALL);
        header.add(left, BorderLayout.WEST);
        header.add(countLabel, BorderLayout.EAST);

        table.setRowHeight(40);
        table.setFont(AppTheme.FONT_BODY);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setShowGrid(false);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        int[] widths = {90, 220, 90, 80, 90};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JTableHeader th = table.getTableHeader();
        th.setReorderingAllowed(false);
        th.setResizingAllowed(true);
        th.setPreferredSize(new Dimension(0, 40));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    c.setBackground(theme.selection);
                } else if (row == hoverRow) {
                    c.setBackground(theme.tableHover);
                } else {
                    c.setBackground(row % 2 == 0 ? theme.card : theme.tableAlt);
                }
                setHorizontalAlignment(column == 1 ? LEFT : CENTER);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setForeground(theme.text);
                setFont(AppTheme.FONT_BODY);

                if (column == 0) {
                    setForeground(theme.primary);
                    setFont(AppTheme.FONT_BOLD_SMALL);
                }
                if (column == 3 && value != null) {
                    setForeground(theme.primary);
                    setFont(AppTheme.FONT_BOLD_SMALL);
                }
                if (column == 4 && value != null) {
                    if ("Pass".equals(value.toString())) {
                        setForeground(theme.success);
                        setFont(AppTheme.FONT_BOLD_SMALL);
                    } else if ("Fail".equals(value.toString())) {
                        setForeground(theme.danger);
                        setFont(AppTheme.FONT_BOLD_SMALL);
                    }
                }
                return c;
            }
        });

        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row != hoverRow) {
                    hoverRow = row;
                    table.repaint();
                }
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
                table.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    Student s = getSelectedStudent();
                    if (s != null && rowActionListener != null) {
                        rowActionListener.onView(s);
                    } else if (s != null && selectionListener != null) {
                        selectionListener.accept(s);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowPopup(e);
            }
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && selectionListener != null) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    selectionListener.accept(model.getStudentAt(row));
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(theme.border, 1, true));
        scroll.getViewport().setBackground(theme.card);
        scroll.setOpaque(false);

        tableHost.add(scroll, "table");
        tableHost.add(emptyPanel, "empty");
        tableCards.show(tableHost, "empty");

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(8, 4, 0, 4));
        tipLabel.setFont(AppTheme.FONT_SMALL);
        tipLabel.setForeground(theme.textMuted);
        tipLabel.setHorizontalAlignment(SwingConstants.LEFT);
        footer.add(tipLabel, BorderLayout.WEST);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 0));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(4, 8, 8, 8));
        body.add(north, BorderLayout.NORTH);
        body.add(tableHost, BorderLayout.CENTER);
        body.add(footer, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        return scroll;
    }

    private void maybeShowPopup(MouseEvent e) {
        if (!e.isPopupTrigger()) return;
        int row = table.rowAtPoint(e.getPoint());
        if (row >= 0) {
            table.setRowSelectionInterval(row, row);
        }
        Student s = getSelectedStudent();
        if (s == null) return;

        JPopupMenu menu = new JPopupMenu();
        menu.add(menuItem("View", () -> {
            if (rowActionListener != null) rowActionListener.onView(s);
            else if (selectionListener != null) selectionListener.accept(s);
        }));
        menu.add(menuItem("Update", () -> {
            if (rowActionListener != null) rowActionListener.onUpdate(s);
        }));
        menu.add(menuItem("Delete", () -> {
            if (rowActionListener != null) rowActionListener.onDelete(s);
        }));
        menu.addSeparator();
        menu.add(menuItem("Copy Student ID", () -> copyText(s.getStudentId())));
        menu.add(menuItem("Copy Student Name", () -> copyText(s.getStudentName())));
        menu.show(e.getComponent(), e.getX(), e.getY());
    }

    private JMenuItem menuItem(String text, Runnable action) {
        JMenuItem mi = new JMenuItem(text);
        mi.addActionListener(e -> action.run());
        return mi;
    }

    private void copyText(String text) {
        if (text == null) return;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
    }


    private JPanel createEmptyPanel() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setOpaque(true);
        empty.setBackground(theme.card);
        empty.setBorder(BorderFactory.createLineBorder(theme.border, 1, true));
        JLabel msg = new JLabel(
            "<html><div style='text-align:center;width:320px;'>"
                + "<b style='font-size:14px;'>No student records found.</b><br/><br/>"
                + "Fill the Student Form and click <b>Save</b> to create your first record.<br/>"
                + "Or clear search filters if you expected results."
                + "</div></html>",
            SwingConstants.CENTER);
        msg.setFont(AppTheme.FONT_BODY);
        msg.setForeground(theme.textMuted);
        empty.add(msg, new GridBagConstraints());
        return empty;
    }

    /**
     * Focused table model — key columns only; subject marks live in details.
     */
    @SuppressWarnings("serial")
    private static class StudentTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
            "ID", "Student Name", "Average", "Grade", "Status"
        };

        private final List<Student> rows = new ArrayList<>();

        public void setStudents(List<Student> students) {
            rows.clear();
            if (students != null) {
                rows.addAll(students);
            }
            fireTableDataChanged();
        }

        public Student getStudentAt(int rowIndex) {
            if (rowIndex < 0 || rowIndex >= rows.size()) {
                return null;
            }
            return rows.get(rowIndex);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Student s = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> s.getStudentId();
                case 1 -> s.getStudentName();
                case 2 -> fmt(s.getAverage());
                case 3 -> s.getGrade();
                case 4 -> s.getStatus();
                default -> "";
            };
        }

        private static String fmt(double value) {
            return value == Math.rint(value)
                ? String.format("%.0f", value) : String.format("%.2f", value);
        }
    }
}
