package ui;

import model.Student;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * JTable model for student records including rank.
 */
public class StudentTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "Rank", "ID", "Name", "Math", "Science", "English", "History", "Computer",
        "Total", "Avg", "%", "High", "Low", "Grade", "Status"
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
            case 0 -> s.getRank() > 0 ? s.getRank() : "-";
            case 1 -> s.getStudentId();
            case 2 -> s.getStudentName();
            case 3 -> fmt(s.getMark(0));
            case 4 -> fmt(s.getMark(1));
            case 5 -> fmt(s.getMark(2));
            case 6 -> fmt(s.getMark(3));
            case 7 -> fmt(s.getMark(4));
            case 8 -> fmt(s.getTotal());
            case 9 -> fmt(s.getAverage());
            case 10 -> fmt(s.getPercentage()) + "%";
            case 11 -> fmt(s.getHighest());
            case 12 -> fmt(s.getLowest());
            case 13 -> s.getGrade();
            case 14 -> s.getStatus();
            default -> "";
        };
    }

    private static String fmt(double value) {
        return value == Math.rint(value)
            ? String.format("%.0f", value) : String.format("%.2f", value);
    }
}
