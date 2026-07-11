package ui;

import model.Student;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Consumer;

/**
 * Center table of student records.
 */
public class StudentTablePanel extends JPanel {

    private final AppTheme theme;
    private final StudentTableModel model = new StudentTableModel();
    private final JTable table = new JTable(model);
    private final JLabel countLabel = new JLabel("0 students");
    private Consumer<Student> selectionListener;

    public StudentTablePanel(AppTheme theme) {
        this.theme = theme;
        setLayout(new BorderLayout(0, 8));
        setOpaque(true);
        putClientProperty("cardTitle", "Student Records");
        build();
    }

    public void setSelectionListener(Consumer<Student> listener) {
        this.selectionListener = listener;
    }

    public void setStudents(List<Student> students, int totalCount) {
        model.setStudents(students);
        countLabel.setText(students.size() + " of " + totalCount + " students");
    }

    public void clearSelection() {
        table.clearSelection();
    }

    public void applyTheme() {
        UiCards.styleCard(this, theme);
        table.setBackground(theme.card);
        table.setForeground(theme.text);
        table.setSelectionBackground(theme.selection);
        table.setSelectionForeground(theme.text);
        JTableHeader th = table.getTableHeader();
        th.setBackground(theme.primary);
        th.setForeground(Color.WHITE);
        th.setFont(AppTheme.FONT_BOLD_SMALL);
        countLabel.setForeground(theme.textMuted);
        table.repaint();
    }

    private void build() {
        table.setRowHeight(32);
        table.setFont(AppTheme.FONT_BODY);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);

        int[] widths = {50, 70, 120, 55, 60, 60, 60, 65, 55, 55, 60, 50, 50, 55, 55};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                c.setBackground(isSelected ? theme.selection : (row % 2 == 0 ? theme.card : theme.tableAlt));
                setHorizontalAlignment(column <= 2 ? LEFT : CENTER);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                setForeground(theme.text);
                setFont(AppTheme.FONT_BODY);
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

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && selectionListener != null) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    selectionListener.accept(model.getStudentAt(row));
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(theme.border));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        countLabel.setFont(AppTheme.FONT_SMALL);
        JLabel tip = new JLabel("Select a row for details  •  Ctrl+S Save  •  F5 Refresh");
        tip.setFont(AppTheme.FONT_SMALL);
        tip.setForeground(theme.textMuted);
        tip.setHorizontalAlignment(SwingConstants.RIGHT);
        bottom.add(countLabel, BorderLayout.WEST);
        bottom.add(tip, BorderLayout.EAST);

        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }
}
