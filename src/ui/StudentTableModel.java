package ui;

import model.Student;
import service.GradeTrackerService;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Table model backing the student JTable, including class rank.
 */
public class StudentTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "Rank", "ID", "Name", "Math", "Science", "English", "History", "Computer",
        "Total", "Avg", "%", "High", "Low", "Grade", "Status"
    };

    private final List<Student> rows = new ArrayList<>();
    private GradeTrackerService rankSource;

    public void setRankSource(GradeTrackerService service) {
        this.rankSource = service;
    }

    public void setStudents(List<Student> students) {
        rows.clear();
        rows.addAll(students);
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
            case 0 -> rankSource == null ? "-" : rankSource.getRank(s);
            case 1 -> s.getStudentId();
            case 2 -> s.getName();
            case 3 -> format(s.getMark(0));
            case 4 -> format(s.getMark(1));
            case 5 -> format(s.getMark(2));
            case 6 -> format(s.getMark(3));
            case 7 -> format(s.getMark(4));
            case 8 -> format(s.getTotal());
            case 9 -> format(s.getAverage());
            case 10 -> format(s.getPercentage()) + "%";
            case 11 -> format(s.getHighest());
            case 12 -> format(s.getLowest());
            case 13 -> s.getGrade();
            case 14 -> s.getStatus();
            default -> "";
        };
    }

    private static String format(double value) {
        if (value == Math.rint(value)) {
            return String.format("%.0f", value);
        }
        return String.format("%.2f", value);
    }
}
