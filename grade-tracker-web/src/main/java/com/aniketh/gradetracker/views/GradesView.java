package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.aniketh.gradetracker.service.StudentService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Grades page: pick a student, add or update a subject mark, see their result.
 * URL also supports ?student=CS101 so the "Marks" button on the Students page jumps straight here.
 */
@Route(value = "grades", layout = MainLayout.class)
@PageTitle("Grades | Student Grade Tracker")
public class GradesView extends VerticalLayout implements HasUrlParameter<String> {

    private final StudentService studentService;
    private final GradeService gradeService;

    private final ComboBox<Student> studentPicker = new ComboBox<>("Student");
    private final ComboBox<String> subjectBox = new ComboBox<>("Subject");
    private final NumberField marksField = new NumberField("Marks (0 to 100)");
    private final Button saveButton = new Button("Save mark");

    private final Grid<Grade> gradesGrid = new Grid<>(Grade.class, false);
    private final Div resultPanel = new Div();

    private String pendingStudentId;

    public GradesView(StudentService studentService, GradeService gradeService) {
        this.studentService = studentService;
        this.gradeService = gradeService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Grades");
        title.getStyle().set("margin", "0");
        add(title);

        add(buildStudentPicker());
        add(buildEntryForm());
        add(buildResultPanel());
        add(buildGradesGrid());
        expand(gradesGrid);

        loadStudents();
        loadSubjects();
        updateFormEnabled();
    }

    // ------------------------------------------------------------------
    // URL parameter: /grades/CS101 or /grades?student=CS101
    // ------------------------------------------------------------------

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter String parameter) {
        if (parameter != null && !parameter.isBlank()) {
            pendingStudentId = parameter.trim();
            return;
        }
        List<String> q = event.getLocation().getQueryParameters()
                .getParameters().getOrDefault("student", List.of());
        if (!q.isEmpty()) {
            pendingStudentId = q.get(0).trim();
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (pendingStudentId != null) {
            studentService.findById(pendingStudentId)
                    .ifPresent(studentPicker::setValue);
            pendingStudentId = null;
        }
    }

    // ------------------------------------------------------------------
    // Top: student picker
    // ------------------------------------------------------------------

    private HorizontalLayout buildStudentPicker() {
        studentPicker.setPlaceholder("Pick a student");
        studentPicker.setItemLabelGenerator(s -> s.getStudentId() + " - " + s.getStudentName());
        studentPicker.setWidth("360px");
        studentPicker.setClearButtonVisible(true);
        studentPicker.addValueChangeListener(e -> {
            updateFormEnabled();
            refreshForSelected();
        });

        HorizontalLayout row = new HorizontalLayout(studentPicker);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.END);
        return row;
    }

    // ------------------------------------------------------------------
    // Middle: subject + marks + save
    // ------------------------------------------------------------------

    private Div buildEntryForm() {
        subjectBox.setPlaceholder("Pick or type a subject");
        subjectBox.setAllowCustomValue(true);
        subjectBox.setClearButtonVisible(true);
        subjectBox.setWidth("260px");
        subjectBox.addCustomValueSetListener(e -> subjectBox.setValue(e.getDetail()));

        marksField.setMin(0);
        marksField.setMax(100);
        marksField.setStep(0.5);
        marksField.setWidth("180px");
        marksField.setStepButtonsVisible(true);

        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickShortcut(Key.ENTER);
        saveButton.addClickListener(e -> saveMark());

        HorizontalLayout row = new HorizontalLayout(subjectBox, marksField, saveButton);
        row.setAlignItems(FlexComponent.Alignment.END);
        row.setSpacing(true);

        Div box = new Div(row);
        styleBox(box);
        return box;
    }

    // ------------------------------------------------------------------
    // Result panel (total, percentage, grade, status, rank)
    // ------------------------------------------------------------------

    private Div buildResultPanel() {
        styleBox(resultPanel);
        return resultPanel;
    }

    private void renderResult(Optional<StudentResult> maybe) {
        resultPanel.removeAll();

        if (maybe.isEmpty()) {
            Paragraph hint = new Paragraph("Pick a student to see their result.");
            hint.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color)");
            resultPanel.add(hint);
            return;
        }

        StudentResult r = maybe.get();
        H3 name = new H3(r.student().getStudentName() + "  (" + r.student().getStudentId() + ")");
        name.getStyle().set("margin", "0 0 var(--lumo-space-s) 0");
        resultPanel.add(name);

        if (!r.hasMarks()) {
            Paragraph none = new Paragraph("No marks yet. Add the first subject below.");
            none.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color)");
            resultPanel.add(none);
            return;
        }

        Div grid = new Div(
                stat("Subjects", String.valueOf(r.subjectCount())),
                stat("Total", oneDecimal(r.total())),
                stat("Percentage", oneDecimal(r.percentage()) + "%"),
                stat("Grade", r.grade()),
                stat("Status", r.status()),
                stat("Rank", String.valueOf(r.rank())),
                stat("Highest", oneDecimal(r.highest())),
                stat("Lowest", oneDecimal(r.lowest())));
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(130px, 1fr))")
                .set("gap", "var(--lumo-space-m)");
        resultPanel.add(grid);
    }

    private Div stat(String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");

        Span valueSpan = new Span(value);
        valueSpan.getStyle()
                .set("font-size", "var(--lumo-font-size-xl)")
                .set("font-weight", "700");

        Div box = new Div(labelSpan, valueSpan);
        box.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "2px");
        return box;
    }

    // ------------------------------------------------------------------
    // Bottom: list of this student's marks
    // ------------------------------------------------------------------

    private Grid<Grade> buildGradesGrid() {
        gradesGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        gradesGrid.setMinHeight("260px");
        gradesGrid.setSelectionMode(Grid.SelectionMode.NONE);

        gradesGrid.addColumn(Grade::getSubjectName)
                .setHeader("Subject")
                .setSortable(true)
                .setComparator(Comparator.comparing(Grade::getSubjectName, String.CASE_INSENSITIVE_ORDER))
                .setFlexGrow(1);

        gradesGrid.addColumn(g -> oneDecimal(g.getMarks()))
                .setHeader("Marks")
                .setSortable(true)
                .setComparator(Comparator.comparingDouble(Grade::getMarks))
                .setAutoWidth(true)
                .setFlexGrow(0);

        gradesGrid.addComponentColumn(this::rowActions)
                .setHeader("Actions")
                .setAutoWidth(true)
                .setFlexGrow(0);

        return gradesGrid;
    }

    private HorizontalLayout rowActions(Grade grade) {
        Button edit = new Button(VaadinIcon.EDIT.create());
        edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ICON);
        edit.setAriaLabel("Edit");
        edit.getElement().setAttribute("title", "Edit");
        edit.addClickListener(e -> loadIntoForm(grade));

        Button delete = new Button(VaadinIcon.TRASH.create());
        delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ICON,
                ButtonVariant.LUMO_ERROR);
        delete.setAriaLabel("Delete");
        delete.getElement().setAttribute("title", "Delete");
        delete.addClickListener(e -> confirmDelete(grade));

        HorizontalLayout row = new HorizontalLayout(edit, delete);
        row.setSpacing(false);
        row.setPadding(false);
        return row;
    }

    private void loadIntoForm(Grade grade) {
        subjectBox.setValue(grade.getSubjectName());
        marksField.setValue(grade.getMarks());
        marksField.focus();
    }

    private void confirmDelete(Grade grade) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete mark?");
        dialog.setText("Remove " + grade.getSubjectName() + " (" + oneDecimal(grade.getMarks()) + ")?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                gradeService.deleteGrade(grade.getId());
                success("Mark deleted.");
            } catch (IllegalArgumentException ex) {
                error(ex.getMessage());
            } catch (RuntimeException ex) {
                error("Could not delete the mark. Please try again.");
            }
            refreshForSelected();
        });
        dialog.open();
    }

    // ------------------------------------------------------------------
    // Save mark
    // ------------------------------------------------------------------

    private void saveMark() {
        Student student = studentPicker.getValue();
        if (student == null) {
            error("Pick a student first.");
            return;
        }
        String subject = subjectBox.getValue();
        Double mark = marksField.getValue();
        try {
            gradeService.saveMark(student.getStudentId(), subject, mark);
            success("Mark saved.");
            subjectBox.clear();
            marksField.clear();
            subjectBox.focus();
            loadSubjects();
            refreshForSelected();
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
        } catch (RuntimeException ex) {
            error("Could not save the mark. Please try again.");
        }
    }

    // ------------------------------------------------------------------
    // Data loading
    // ------------------------------------------------------------------

    private void loadStudents() {
        studentPicker.setItems(studentService.findAll());
    }

    private void loadSubjects() {
        subjectBox.setItems(gradeService.subjectNames());
    }

    private void refreshForSelected() {
        Student selected = studentPicker.getValue();
        if (selected == null) {
            gradesGrid.setItems(List.of());
            renderResult(Optional.empty());
            return;
        }
        gradesGrid.setItems(gradeService.findByStudent(selected.getStudentId()));
        renderResult(gradeService.getResult(selected.getStudentId()));
    }

    private void updateFormEnabled() {
        boolean enabled = studentPicker.getValue() != null;
        subjectBox.setEnabled(enabled);
        marksField.setEnabled(enabled);
        saveButton.setEnabled(enabled);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void styleBox(Div box) {
        box.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-shadow", "var(--lumo-box-shadow-xs)")
                .set("padding", "var(--lumo-space-m)")
                .set("width", "100%");
    }

    private static String oneDecimal(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static void success(String text) {
        Notification n = Notification.show(text, 3000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private static void error(String text) {
        Notification n = Notification.show(text == null ? "Something went wrong." : text,
                4000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
