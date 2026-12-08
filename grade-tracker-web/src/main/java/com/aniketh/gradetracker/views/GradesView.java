package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.aniketh.gradetracker.service.StudentService;
import com.aniketh.gradetracker.service.SubjectService;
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
import com.vaadin.flow.component.icon.Icon;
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
import jakarta.annotation.security.PermitAll;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Grades workspace.
 *
 * Nothing but the student picker is shown until a student is selected. After
 * selecting, the page shows (top to bottom): profile strip, entry form next to
 * the result numbers, and the marks table. The form pre-selects the next
 * subject that has no mark yet, so a whole sheet can be entered quickly.
 *
 * URL also supports ?student=CS101 so the "Marks" button on the Students page
 * jumps straight here.
 */
@Route(value = "grades", layout = MainLayout.class)
@PageTitle("Grades | Student Grade Tracker")
@PermitAll
public class GradesView extends VerticalLayout implements HasUrlParameter<String> {

    private final StudentService studentService;
    private final GradeService gradeService;
    private final SubjectService subjectService;

    private final ComboBox<Student> studentPicker = new ComboBox<>("Student");

    private final Div emptyState = new Div();
    private final VerticalLayout workspace = new VerticalLayout();

    private final Div profileStrip = new Div();
    private final Div statsPanel = new Div();

    private final Span entryTitle = new Span("Add or update a mark");
    private final ComboBox<String> subjectBox = new ComboBox<>("Subject");
    private final NumberField marksField = new NumberField("Marks (0 to 100)");
    private final Button saveButton = new Button("Save mark", VaadinIcon.CHECK.create());
    private final Button cancelEditButton = new Button("Cancel edit");
    private final Div missingRow = new Div();

    private final Span marksCountLabel = new Span();
    private final HorizontalLayout selectionBar = new HorizontalLayout();
    private final Span selectionCountLabel = new Span();
    private final Grid<Grade> gradesGrid = new Grid<>(Grade.class, false);
    private final Div noMarksHint = new Div();

    private Grade editingGrade;
    private String pendingStudentId;

    public GradesView(StudentService studentService,
                      GradeService gradeService,
                      SubjectService subjectService) {
        this.studentService = studentService;
        this.gradeService = gradeService;
        this.subjectService = subjectService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Grades");
        title.getStyle().set("margin", "0");

        add(title, buildStudentPicker(), buildEmptyState(), buildWorkspace());

        loadStudents();
        loadSubjects();
        refreshForSelected();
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
            Optional<Student> found = studentService.findById(pendingStudentId);
            if (found.isPresent()) {
                studentPicker.setValue(found.get());
            } else {
                error("Student " + pendingStudentId + " was not found in your records.");
            }
            pendingStudentId = null;
        }
    }

    // ------------------------------------------------------------------
    // Student picker
    // ------------------------------------------------------------------

    private Div buildStudentPicker() {
        studentPicker.setPlaceholder("Search by ID or name");
        studentPicker.setItemLabelGenerator(s -> s.getStudentId() + " - " + s.getStudentName());
        studentPicker.setPrefixComponent(VaadinIcon.SEARCH.create());
        studentPicker.setWidth("420px");
        studentPicker.setMaxWidth("100%");
        studentPicker.setClearButtonVisible(true);
        studentPicker.addValueChangeListener(e -> {
            cancelEdit();
            subjectBox.clear();
            marksField.clear();
            refreshForSelected();
            updateUrl();
        });

        Div box = new Div(studentPicker);
        styleCard(box);
        return box;
    }

    // ------------------------------------------------------------------
    // Empty state (no student selected)
    // ------------------------------------------------------------------

    private Div buildEmptyState() {
        Icon icon = VaadinIcon.CLIPBOARD_USER.create();
        icon.setSize("44px");
        icon.getStyle().set("color", "var(--lumo-primary-color)");

        H3 heading = new H3("Select a student to manage marks");
        heading.getStyle().set("margin", "12px 0 4px 0");

        Paragraph text = new Paragraph(
                "Use the search box above. You can type an ID like CS101 or part of a name.");
        text.getStyle()
                .set("margin", "0")
                .set("color", "var(--lumo-secondary-text-color)");

        Button goToStudents = new Button("Go to Students page", VaadinIcon.ARROW_RIGHT.create());
        goToStudents.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        goToStudents.getStyle().set("margin-top", "14px");
        goToStudents.addClickListener(e ->
                getUI().ifPresent(ui -> ui.navigate("students")));

        emptyState.add(icon, heading, text, goToStudents);
        styleCard(emptyState);
        emptyState.getStyle()
                .set("text-align", "center")
                .set("padding", "var(--lumo-space-xl)")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("align-items", "center");
        return emptyState;
    }

    // ------------------------------------------------------------------
    // Workspace (visible only when a student is selected)
    // ------------------------------------------------------------------

    private VerticalLayout buildWorkspace() {
        workspace.setPadding(false);
        workspace.setSpacing(true);
        workspace.setWidthFull();

        styleCard(profileStrip);

        Div entryCard = buildEntryCard();

        styleCard(statsPanel);

        Div twoColumns = new Div(entryCard, statsPanel);
        twoColumns.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "var(--lumo-space-m)")
                .set("width", "100%")
                .set("align-items", "start");

        workspace.add(profileStrip, twoColumns, buildMarksCard());
        return workspace;
    }

    private Div buildEntryCard() {
        entryTitle.getStyle()
                .set("font-weight", "800")
                .set("font-size", "var(--lumo-font-size-l)");

        subjectBox.setPlaceholder("Pick or type a subject");
        subjectBox.setAllowCustomValue(true);
        subjectBox.setClearButtonVisible(true);
        subjectBox.setWidthFull();
        subjectBox.addCustomValueSetListener(e -> subjectBox.setValue(e.getDetail()));

        marksField.setMin(0);
        marksField.setMax(100);
        marksField.setStep(0.5);
        marksField.setStepButtonsVisible(true);
        marksField.setWidthFull();

        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(e -> saveMark());

        cancelEditButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        cancelEditButton.setVisible(false);
        cancelEditButton.addClickListener(e -> {
            cancelEdit();
            subjectBox.clear();
            marksField.clear();
            refreshForSelected();
        });

        HorizontalLayout buttons = new HorizontalLayout(saveButton, cancelEditButton);
        buttons.setSpacing(true);
        buttons.setAlignItems(FlexComponent.Alignment.CENTER);

        Span missingLabel = new Span("Not entered yet (click to pick):");
        missingLabel.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("display", "block")
                .set("margin-top", "var(--lumo-space-s)");

        missingRow.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("gap", "6px")
                .set("margin-top", "4px");

        VerticalLayout content = new VerticalLayout(
                entryTitle, subjectBox, marksField, buttons, missingLabel, missingRow);
        content.setPadding(false);
        content.setSpacing(true);

        Div card = new Div(content);
        styleCard(card);

        // Enter saves only while the cursor is inside this card
        saveButton.addClickShortcut(Key.ENTER).listenOn(card);
        return card;
    }

    private Div buildMarksCard() {
        Span heading = new Span("Marks");
        heading.getStyle()
                .set("font-weight", "800")
                .set("font-size", "var(--lumo-font-size-l)");

        marksCountLabel.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        HorizontalLayout header = new HorizontalLayout(heading, marksCountLabel);
        header.setAlignItems(FlexComponent.Alignment.BASELINE);
        header.setSpacing(true);

        configureGrid();

        Paragraph hintText = new Paragraph(
                "No marks yet. Pick a subject on the left, type the marks and press Save.");
        hintText.getStyle()
                .set("margin", "0")
                .set("color", "var(--lumo-secondary-text-color)");
        noMarksHint.add(hintText);
        noMarksHint.getStyle().set("padding", "var(--lumo-space-m) 0");

        Div card = new Div(header, buildSelectionBar(), gradesGrid, noMarksHint);
        styleCard(card);
        return card;
    }

    private HorizontalLayout buildSelectionBar() {
        selectionCountLabel.getStyle()
                .set("font-weight", "700")
                .set("font-size", "var(--lumo-font-size-s)");

        Button deleteSelected = new Button("Delete selected", VaadinIcon.TRASH.create());
        deleteSelected.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR,
                ButtonVariant.LUMO_SMALL);
        deleteSelected.addClickListener(e -> confirmDeleteSelected());

        Button clearBtn = new Button("Clear", e -> gradesGrid.deselectAll());
        clearBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        selectionBar.add(selectionCountLabel, deleteSelected, clearBtn);
        selectionBar.setWidthFull();
        selectionBar.setAlignItems(FlexComponent.Alignment.CENTER);
        selectionBar.expand(selectionCountLabel);
        selectionBar.setSpacing(true);
        selectionBar.setVisible(false);
        selectionBar.getStyle()
                .set("margin-top", "var(--lumo-space-s)")
                .set("padding", "var(--lumo-space-xs) var(--lumo-space-s)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("background", "var(--lumo-contrast-5pct)");
        return selectionBar;
    }

    private void updateSelectionBar() {
        int count = gradesGrid.getSelectedItems().size();
        selectionBar.setVisible(count > 0);
        if (count > 0) {
            selectionCountLabel.setText(count + " selected");
        }
    }

    private void configureGrid() {
        gradesGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        gradesGrid.setAllRowsVisible(true);
        gradesGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        gradesGrid.addSelectionListener(e -> updateSelectionBar());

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

    // ------------------------------------------------------------------
    // Edit mode
    // ------------------------------------------------------------------

    private void loadIntoForm(Grade grade) {
        editingGrade = grade;
        subjectBox.setReadOnly(false);
        subjectBox.setValue(grade.getSubjectName());
        subjectBox.setReadOnly(true);
        marksField.setValue(grade.getMarks());
        entryTitle.setText("Editing " + grade.getSubjectName());
        saveButton.setText("Update mark");
        cancelEditButton.setVisible(true);
        marksField.focus();
    }

    private void cancelEdit() {
        editingGrade = null;
        subjectBox.setReadOnly(false);
        entryTitle.setText("Add or update a mark");
        saveButton.setText("Save mark");
        cancelEditButton.setVisible(false);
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
            cancelEdit();
            subjectBox.clear();
            marksField.clear();
            refreshForSelected();
        });
        dialog.open();
    }

    private void confirmDeleteSelected() {
        Set<Grade> selected = new LinkedHashSet<>(gradesGrid.getSelectedItems());
        if (selected.isEmpty()) {
            return;
        }

        String subjects = selected.stream()
                .map(Grade::getSubjectName)
                .collect(Collectors.joining(", "));
        List<Long> ids = selected.stream()
                .map(Grade::getId)
                .filter(Objects::nonNull)
                .toList();

        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete " + selected.size()
                + (selected.size() == 1 ? " mark?" : " marks?"));
        dialog.setText("Remove marks for: " + subjects + "?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                int deleted = gradeService.deleteMarks(ids);
                if (editingGrade != null && editingGrade.getId() != null
                        && ids.contains(editingGrade.getId())) {
                    cancelEdit();
                    subjectBox.clear();
                    marksField.clear();
                }
                success(deleted + (deleted == 1 ? " mark deleted." : " marks deleted."));
            } catch (IllegalArgumentException ex) {
                error(ex.getMessage());
            } catch (RuntimeException ex) {
                error("Could not delete selected marks. Please try again.");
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
        if (subject == null || subject.isBlank()) {
            error("Pick or type a subject.");
            return;
        }

        Double mark = marksField.getValue();
        if (mark == null) {
            error("Enter the marks for " + subject.trim() + ".");
            return;
        }

        try {
            gradeService.saveMark(student.getStudentId(), subject, mark);

            // A subject typed here joins the user's subject list in Settings
            try {
                subjectService.addIfMissing(subject);
            } catch (IllegalArgumentException ex) {
                warning("Mark saved, but \"" + subject.trim()
                        + "\" could not be added to Settings: " + ex.getMessage());
            } catch (RuntimeException ex) {
                warning("Mark saved, but \"" + subject.trim()
                        + "\" could not be added to Settings.");
            }

            success(subject.trim() + " saved.");

            cancelEdit();
            subjectBox.clear();
            marksField.clear();
            loadSubjects();
            refreshForSelected();

            if (subjectBox.isEmpty()) {
                subjectBox.focus();
            } else {
                marksField.focus();
            }
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
        } catch (RuntimeException ex) {
            error("Could not save the mark. Please try again.");
        }
    }

    // ------------------------------------------------------------------
    // Data loading and rendering
    // ------------------------------------------------------------------

    private void loadStudents() {
        studentPicker.setItems(studentService.findAll());
    }

    private void loadSubjects() {
        subjectBox.setItems(gradeService.subjectNames());
    }

    private void refreshForSelected() {
        Student selected = studentPicker.getValue();
        boolean hasStudent = selected != null;

        emptyState.setVisible(!hasStudent);
        workspace.setVisible(hasStudent);

        gradesGrid.deselectAll();

        if (!hasStudent) {
            gradesGrid.setItems(List.of());
            updateSelectionBar();
            return;
        }

        List<Grade> grades = gradeService.findByStudent(selected.getStudentId());
        gradesGrid.setItems(grades);
        updateSelectionBar();

        boolean hasGrades = !grades.isEmpty();
        gradesGrid.setVisible(hasGrades);
        noMarksHint.setVisible(!hasGrades);
        marksCountLabel.setText(hasGrades
                ? grades.size() + (grades.size() == 1 ? " subject" : " subjects")
                : "");

        Optional<StudentResult> result = gradeService.getResult(selected.getStudentId());
        renderProfile(selected, result);
        renderStats(result);

        List<String> missing = missingSubjects(grades);
        renderMissing(missing);

        if (editingGrade == null && subjectBox.isEmpty() && !missing.isEmpty()) {
            subjectBox.setValue(missing.get(0));
        }
    }

    private List<String> missingSubjects(List<Grade> grades) {
        List<String> missing = new ArrayList<>();
        for (String subject : gradeService.subjectNames()) {
            boolean entered = grades.stream()
                    .anyMatch(g -> g.getSubjectName().equalsIgnoreCase(subject));
            if (!entered) {
                missing.add(subject);
            }
        }
        return missing;
    }

    private void renderMissing(List<String> missing) {
        missingRow.removeAll();

        if (missing.isEmpty()) {
            Span done = new Span("All subjects in your list have marks.");
            done.getStyle()
                    .set("font-size", "var(--lumo-font-size-xs)")
                    .set("color", "var(--lumo-success-text-color)");
            missingRow.add(done);
            return;
        }

        for (String subject : missing) {
            Button chip = new Button(subject);
            chip.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_CONTRAST);
            chip.getStyle().set("border-radius", "999px");
            chip.addClickListener(e -> {
                if (editingGrade != null) {
                    cancelEdit();
                    marksField.clear();
                }
                subjectBox.setValue(subject);
                marksField.focus();
            });
            missingRow.add(chip);
        }
    }

    private void renderProfile(Student student, Optional<StudentResult> maybe) {
        profileStrip.removeAll();

        Span avatar = new Span(initials(student.getStudentName()));
        avatar.addClassName("gt-avatar");

        Span name = new Span(student.getStudentName());
        name.getStyle()
                .set("font-weight", "800")
                .set("font-size", "var(--lumo-font-size-l)")
                .set("display", "block");

        Span id = new Span("ID: " + student.getStudentId());
        id.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("display", "block");

        Div text = new Div(name, id);

        HorizontalLayout left = new HorizontalLayout(avatar, text);
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setSpacing(true);

        HorizontalLayout row = new HorizontalLayout(left);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.expand(left);

        if (maybe.isPresent() && maybe.get().hasMarks()) {
            StudentResult r = maybe.get();
            row.add(badge("Rank #" + r.rank(), "badge contrast"));
            row.add(badge("Grade " + r.grade(), "badge"));
            row.add(badge(r.status(), r.isPass() ? "badge success" : "badge error"));
        } else {
            row.add(badge("No marks yet", "badge contrast"));
        }

        profileStrip.add(row);
    }

    private void renderStats(Optional<StudentResult> maybe) {
        statsPanel.removeAll();

        Span heading = new Span("Result");
        heading.getStyle()
                .set("font-weight", "800")
                .set("font-size", "var(--lumo-font-size-l)")
                .set("display", "block")
                .set("margin-bottom", "var(--lumo-space-s)");
        statsPanel.add(heading);

        if (maybe.isEmpty() || !maybe.get().hasMarks()) {
            Paragraph none = new Paragraph("Result appears here after the first mark is saved.");
            none.getStyle()
                    .set("margin", "0")
                    .set("color", "var(--lumo-secondary-text-color)");
            statsPanel.add(none);
            return;
        }

        StudentResult r = maybe.get();
        Div grid = new Div(
                stat("Percentage", oneDecimal(r.percentage()) + "%"),
                stat("Total", oneDecimal(r.total())),
                stat("Average", oneDecimal(r.average())),
                stat("Subjects", String.valueOf(r.subjectCount())),
                stat("Highest", oneDecimal(r.highest())),
                stat("Lowest", oneDecimal(r.lowest())));
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(110px, 1fr))")
                .set("gap", "var(--lumo-space-m)");
        statsPanel.add(grid);
    }

    private Div stat(String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("text-transform", "uppercase")
                .set("letter-spacing", "0.05em");

        Span valueSpan = new Span(value);
        valueSpan.getStyle()
                .set("font-size", "var(--lumo-font-size-xl)")
                .set("font-weight", "800");

        Div box = new Div(labelSpan, valueSpan);
        box.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "2px");
        return box;
    }

    // ------------------------------------------------------------------
    // URL (so refresh keeps the selected student)
    // ------------------------------------------------------------------

    private void updateUrl() {
        Student selected = studentPicker.getValue();
        String url = selected == null
                ? "/grades"
                : "/grades?student=" + java.net.URLEncoder.encode(
                        selected.getStudentId(), java.nio.charset.StandardCharsets.UTF_8);

        getUI().ifPresent(ui ->
                ui.getPage().executeJs("window.history.replaceState(null, '', $0);", url));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Span badge(String text, String theme) {
        Span span = new Span(text);
        span.getElement().getThemeList().add(theme);
        span.getStyle().set("font-weight", "700");
        return span;
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 && !parts[1].isEmpty()
                ? parts[1].substring(0, 1)
                : (parts[0].length() > 1 ? parts[0].substring(1, 2) : "");
        return (first + second).toUpperCase(Locale.ROOT);
    }

    private static void styleCard(Div box) {
        box.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-shadow", "var(--lumo-box-shadow-xs)")
                .set("padding", "var(--lumo-space-m)")
                .set("width", "100%")
                .set("box-sizing", "border-box");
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

    private static void warning(String text) {
        Notification n = Notification.show(text, 5000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_CONTRAST);
    }
}
