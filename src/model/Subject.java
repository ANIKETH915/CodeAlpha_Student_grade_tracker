package model;

/**
 * Subject entity mapped to the subjects table.
 */
public class Subject {

    private int subjectId;
    private String subjectName;
    private int displayOrder;

    public Subject() {
    }

    public Subject(int subjectId, String subjectName) {
        this.subjectId = subjectId;
        this.subjectName = subjectName;
    }

    public Subject(int subjectId, String subjectName, int displayOrder) {
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.displayOrder = displayOrder;
    }

    public int getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(int subjectId) {
        this.subjectId = subjectId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    /** Editable draft copy for the Subject Management dialog. */
    public Subject copy() {
        return new Subject(subjectId, subjectName, displayOrder);
    }

    @Override
    public String toString() {
        return subjectName;
    }
}
