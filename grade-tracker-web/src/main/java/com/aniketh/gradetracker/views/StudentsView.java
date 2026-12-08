package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.ExportFilter;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.aniketh.gradetracker.service.StudentService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridMultiSelectionModel;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Students page: search, advanced filters, add, edit, delete,
 * and shortcuts to profile / marks entry.
 */
@Route(value = "students", layout = MainLayout.class)
@PageTitle("Students | Student Grade Tracker")
@PermitAll
public class StudentsView extends VerticalLayout {

    private static final String ANY = "Any";

    private final StudentService studentService;
    private final GradeService gradeService;

    private final Grid<StudentResult> grid = new Grid<>();
    private final TextField searchField = new TextField();

    private final ComboBox<String> subjectFilter = new ComboBox<>("Subject");
    private final Select<String> marksCondition = new Select<>();
    private final NumberField markValue = new NumberField("Mark");
    private final NumberField markMin = new NumberField("Min mark");
    private final NumberField markMax = new NumberField("Max mark");

    private final NumberField percentageMin = new NumberField("Min %");
    private final NumberField percentageMax = new NumberField("Max %");

    private final MultiSelectComboBox<String> gradeFilter = new MultiSelectComboBox<>("Grade");
    private final ComboBox<String> statusFilter = new ComboBox<>("Status");

    private final Button advancedButton = new Button("Advanced filters", VaadinIcon.SLIDERS.create());
    private final Button clearFiltersButton = new Button("Clear filters", VaadinIcon.CLOSE_SMALL.create());
    private final Div advancedPanel = new Div();
    private final Span markSubjectHint = new Span("Select a subject to apply the marks condition.");

    private final Div selectionBar = new Div();
    private final Span selectionCountLabel = new Span();
    private final Button selectAllMatchingButton = new Button();

    private final Span countLabel = new Span();

    private List<StudentResult> allResults = List.of();
    private List<StudentResult> shownResults = List.of();
    private Map<String, List<Grade>> marksByStudentId = new HashMap<>();

    public StudentsView(StudentService studentService, GradeService gradeService) {
        this.studentService = studentService;
        this.gradeService = gradeService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        addClassName("gt-animate");

        add(buildHero(), buildToolbar(), buildAdvancedPanel(), buildSelectionBar());

        configureGrid();

        Div gridCard = new Div(grid);
        gridCard.addClassName("gt-card");
        gridCard.setSizeFull();
        gridCard.getStyle()
                .set("padding", "0")
                .set("overflow", "hidden");

        add(gridCard, countLabel);
        expand(gridCard);

        refresh();
    }

    // ------------------------------------------------------------------
    // Header and toolbar
    // ------------------------------------------------------------------

    private Component buildHero() {
        H2 title = new H2("Students");
        title.getStyle().set("margin", "0");

        Span sub = new Span("Manage student profiles, filter records and jump straight into marks entry.");
        sub.addClassName("gt-hero-sub");

        VerticalLayout text = new VerticalLayout(title, sub);
        text.setPadding(false);
        text.setSpacing(false);

        Button addButton = new Button("Add student", VaadinIcon.PLUS.create());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.addClickListener(e ->
                new StudentFormDialog(studentService, null, this::refresh).open());

        HorizontalLayout hero = new HorizontalLayout(text, addButton);
        hero.setWidthFull();
        hero.setAlignItems(FlexComponent.Alignment.CENTER);
        hero.expand(text);
        hero.addClassName("gt-hero");
        return hero;
    }

    private Component buildToolbar() {
        searchField.setPlaceholder("Search by ID or name");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setValueChangeTimeout(250);
        searchField.setWidth("360px");
        searchField.setMaxWidth("100%");
        searchField.addValueChangeListener(e -> applyFilter());

        advancedButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        advancedButton.addClickListener(e -> {
            boolean currentlyHidden = "none".equals(advancedPanel.getStyle().get("display"));

            advancedPanel.getStyle().set("display", currentlyHidden ? "block" : "none");
            advancedButton.setText(currentlyHidden ? "Hide filters" : "Advanced filters");
            advancedButton.setIcon(currentlyHidden ? VaadinIcon.ANGLE_UP.create() : VaadinIcon.SLIDERS.create());
        });

        clearFiltersButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        clearFiltersButton.addClickListener(e -> clearFilters());

        Div hint = new Div(new Span("Filter by subject marks, grade, status or percentage range."));
        hint.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        HorizontalLayout toolbar = new HorizontalLayout(
                searchField, advancedButton, clearFiltersButton, hint);
        toolbar.setWidthFull();
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);
        toolbar.expand(hint);
        toolbar.addClassName("gt-card");
        toolbar.getStyle().set("gap", "var(--lumo-space-s)");
        return toolbar;
    }

    private Component buildAdvancedPanel() {
        subjectFilter.setPlaceholder("Any subject");
        subjectFilter.setClearButtonVisible(true);
        subjectFilter.setWidth("220px");
        subjectFilter.addValueChangeListener(e -> {
            updateMarkFieldsVisibility();
            applyFilter();
        });

        marksCondition.setLabel("Condition");
        marksCondition.setItems(
                ExportFilter.MARK_ANY,
                ExportFilter.MARK_GTE,
                ExportFilter.MARK_LTE,
                ExportFilter.MARK_EQ,
                ExportFilter.MARK_BETWEEN);
        marksCondition.setValue(ExportFilter.MARK_ANY);
        marksCondition.setWidth("150px");
        marksCondition.addValueChangeListener(e -> {
            updateMarkFieldsVisibility();
            applyFilter();
        });

        markValue.setMin(0);
        markValue.setMax(100);
        markValue.setStep(1);
        markValue.setWidth("120px");
        markValue.addValueChangeListener(e -> applyFilter());

        markMin.setMin(0);
        markMin.setMax(100);
        markMin.setStep(1);
        markMin.setWidth("120px");
        markMin.addValueChangeListener(e -> applyFilter());

        markMax.setMin(0);
        markMax.setMax(100);
        markMax.setStep(1);
        markMax.setWidth("120px");
        markMax.addValueChangeListener(e -> applyFilter());

        percentageMin.setMin(0);
        percentageMin.setMax(100);
        percentageMin.setStep(1);
        percentageMin.setWidth("120px");
        percentageMin.addValueChangeListener(e -> applyFilter());

        percentageMax.setMin(0);
        percentageMax.setMax(100);
        percentageMax.setStep(1);
        percentageMax.setWidth("120px");
        percentageMax.addValueChangeListener(e -> applyFilter());

        gradeFilter.setItems(GradeService.GRADE_ORDER);
        gradeFilter.setPlaceholder("Any grade");
        gradeFilter.setClearButtonVisible(true);
        gradeFilter.setWidth("190px");
        gradeFilter.addValueChangeListener(e -> applyFilter());

        statusFilter.setItems(ANY, "Pass", "Fail", "No marks");
        statusFilter.setValue(ANY);
        statusFilter.setClearButtonVisible(false);
        statusFilter.setWidth("160px");
        statusFilter.addValueChangeListener(e -> applyFilter());

        FlexLayout filters = new FlexLayout(
                subjectFilter,
                marksCondition,
                markValue,
                markMin,
                markMax,
                percentageMin,
                percentageMax,
                gradeFilter,
                statusFilter
        );
        filters.setWidthFull();
        filters.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        filters.getStyle()
                .set("gap", "var(--lumo-space-m)")
                .set("align-items", "end");

        markSubjectHint.getStyle()
                .set("display", "none")
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-error-text-color)")
                .set("margin-top", "var(--lumo-space-xs)");

        advancedPanel.add(filters, markSubjectHint);
        advancedPanel.addClassName("gt-card");
        advancedPanel.getStyle()
                .set("display", "none")
                .set("padding", "var(--lumo-space-m)")
                .set("box-sizing", "border-box")
                .set("width", "100%");

        updateMarkFieldsVisibility();
        return advancedPanel;
    }

    private void updateMarkFieldsVisibility() {
        String condition = marksCondition.getValue();

        boolean oneValue = ExportFilter.MARK_GTE.equals(condition)
                || ExportFilter.MARK_LTE.equals(condition)
                || ExportFilter.MARK_EQ.equals(condition);

        boolean between = ExportFilter.MARK_BETWEEN.equals(condition);

        markValue.setVisible(oneValue);
        markMin.setVisible(between);
        markMax.setVisible(between);

        boolean hasSubject = subjectFilter.getValue() != null && !subjectFilter.getValue().isBlank();
        boolean hasCondition = condition != null && !ExportFilter.MARK_ANY.equals(condition);
        markSubjectHint.getStyle().set("display", (hasCondition && !hasSubject) ? "block" : "none");
    }

    // ------------------------------------------------------------------
    // Selection action bar
    // ------------------------------------------------------------------

    private Component buildSelectionBar() {
        selectionCountLabel.getStyle()
                .set("font-weight", "700")
                .set("font-size", "var(--lumo-font-size-s)");

        selectAllMatchingButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
        selectAllMatchingButton.addClickListener(e -> {
            if (!shownResults.isEmpty()) {
                grid.asMultiSelect().setValue(new LinkedHashSet<>(shownResults));
            }
        });

        HorizontalLayout left = new HorizontalLayout(selectionCountLabel, selectAllMatchingButton);
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setSpacing(true);

        Button deleteSelected = new Button("Delete selected", VaadinIcon.TRASH.create());
        deleteSelected.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR,
                ButtonVariant.LUMO_SMALL);
        deleteSelected.addClickListener(e -> confirmDeleteSelected());

        Button clearSelection = new Button("Clear selection", e -> grid.deselectAll());
        clearSelection.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        HorizontalLayout right = new HorizontalLayout(deleteSelected, clearSelection);
        right.setAlignItems(FlexComponent.Alignment.CENTER);
        right.setSpacing(true);

        HorizontalLayout row = new HorizontalLayout(left, right);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.expand(left);
        row.getStyle().set("flex-wrap", "wrap");

        selectionBar.add(row);
        selectionBar.addClassName("gt-card");
        selectionBar.getStyle()
                .set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
                .set("border-left", "4px solid var(--lumo-error-color)");
        selectionBar.setVisible(false);
        return selectionBar;
    }

    private void updateSelectionBar() {
        Set<StudentResult> selected = grid.getSelectedItems();
        int count = selected.size();
        selectionBar.setVisible(count > 0);
        if (count > 0) {
            selectionCountLabel.setText(count + " selected");
            selectAllMatchingButton.setText("Select all " + shownResults.size() + " matching students");
            selectAllMatchingButton.setVisible(count < shownResults.size());
        }
    }

    private void confirmDeleteSelected() {
        Set<StudentResult> selected = new LinkedHashSet<>(grid.getSelectedItems());
        if (selected.isEmpty()) {
            return;
        }

        int count = selected.size();
        String namesPreview = selected.stream()
                .limit(5)
                .map(r -> r.student().getStudentName())
                .collect(Collectors.joining(", "));
        if (count > 5) {
            namesPreview += " and " + (count - 5) + " more";
        }

        List<Long> ids = selected.stream()
                .map(r -> r.student().getId())
                .filter(Objects::nonNull)
                .toList();

        String warningText = "Selected: " + namesPreview
                + ". All their marks will also be permanently deleted. This cannot be undone.";

        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete " + count + (count == 1 ? " student?" : " students?"));
        dialog.setCancelable(true);

        Runnable executeDelete = () -> {
            try {
                int deleted = studentService.deleteMany(ids);
                Notification ok = Notification.show(
                        deleted + (deleted == 1 ? " student deleted" : " students deleted"),
                        3500, Notification.Position.BOTTOM_START);
                ok.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (RuntimeException ex) {
                Notification error = Notification.show(
                        "Could not delete selected students. Please try again.",
                        4000, Notification.Position.MIDDLE);
                error.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
            refresh();
        };

        if (count > 10) {
            TextField verifyField = new TextField("Type DELETE to confirm");
            verifyField.setPlaceholder("DELETE");
            verifyField.setWidthFull();
            verifyField.setValueChangeMode(ValueChangeMode.EAGER);

            Button confirmDelete = new Button("Delete");
            confirmDelete.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            confirmDelete.setEnabled(false);
            confirmDelete.addClickListener(e -> {
                dialog.close();
                executeDelete.run();
            });

            verifyField.addValueChangeListener(e ->
                    confirmDelete.setEnabled("DELETE".equals(e.getValue())));

            VerticalLayout body = new VerticalLayout(new Span(warningText), verifyField);
            body.setPadding(false);
            body.setSpacing(true);
            dialog.setText(body);
            dialog.setConfirmButton(confirmDelete);
        } else {
            dialog.setText(warningText);
            dialog.setConfirmText("Delete");
            dialog.setConfirmButtonTheme("error primary");
            dialog.addConfirmListener(e -> executeDelete.run());
        }

        dialog.open();
    }

    // ------------------------------------------------------------------
    // Grid
    // ------------------------------------------------------------------

    private void configureGrid() {
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.setSizeFull();
        grid.setMinHeight("360px");
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        if (grid.getSelectionModel() instanceof GridMultiSelectionModel<StudentResult> multi) {
            multi.setSelectAllCheckboxVisibility(
                    GridMultiSelectionModel.SelectAllCheckboxVisibility.VISIBLE);
        }
        grid.addSelectionListener(e -> updateSelectionBar());

        grid.addComponentColumn(this::studentCell)
                .setHeader("Student")
                .setKey("student")
                .setSortable(true)
                .setComparator(Comparator.comparing(
                        (StudentResult r) -> r.student().getStudentName(), String.CASE_INSENSITIVE_ORDER))
                .setFlexGrow(1);

        grid.addComponentColumn(this::rankCell)
                .setHeader("Rank")
                .setKey("rank")
                .setSortable(true)
                .setComparator(Comparator.<StudentResult>comparingInt(
                        r -> r.hasMarks() ? r.rank() : Integer.MAX_VALUE))
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addColumn(r -> r.hasMarks() ? String.valueOf(r.subjectCount()) : "-")
                .setHeader("Subjects")
                .setKey("subjects")
                .setSortable(true)
                .setComparator(Comparator.comparingInt(StudentResult::subjectCount))
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addComponentColumn(this::scoreCell)
                .setHeader("Performance")
                .setKey("performance")
                .setSortable(true)
                .setComparator(Comparator.comparingDouble(StudentResult::percentage))
                .setFlexGrow(1);

        grid.addComponentColumn(r -> badge(r.grade(), gradeTheme(r.grade())))
                .setHeader("Grade")
                .setKey("grade")
                .setSortable(true)
                .setComparator(Comparator.comparingInt(
                        (StudentResult r) -> gradeSortIndex(r.grade())))
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addComponentColumn(r -> badge(r.status(), statusTheme(r)))
                .setHeader("Status")
                .setKey("status")
                .setSortable(true)
                .setComparator(Comparator.comparing(StudentResult::status))
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addComponentColumn(this::actionButtons)
                .setHeader("Actions")
                .setKey("actions")
                .setAutoWidth(true)
                .setFlexGrow(0);
    }

    private Component studentCell(StudentResult result) {
        Student student = result.student();

        Span avatar = new Span(initials(student.getStudentName()));
        avatar.addClassName("gt-avatar");

        Span name = new Span(student.getStudentName());
        name.getStyle()
                .set("font-weight", "700")
                .set("display", "block");

        Span id = new Span(student.getStudentId());
        id.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("display", "block");

        Div text = new Div(name, id);

        HorizontalLayout row = new HorizontalLayout(avatar, text);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        return row;
    }

    private Component rankCell(StudentResult result) {
        Span rank = new Span(result.hasMarks() ? "#" + result.rank() : "-");
        rank.getStyle()
                .set("font-weight", "800")
                .set("font-size", "var(--lumo-font-size-l)");

        if (result.hasMarks() && result.rank() <= 3) {
            rank.addClassName("gt-gradient-text");
        }
        return rank;
    }

    private Component scoreCell(StudentResult result) {
        if (!result.hasMarks()) {
            Span empty = new Span("No marks yet");
            empty.getStyle().set("color", "var(--lumo-secondary-text-color)");
            return empty;
        }

        Span percentage = new Span(oneDecimal(result.percentage()) + "%");
        percentage.getStyle()
                .set("font-weight", "800")
                .set("min-width", "58px");

        Div fill = new Div();
        fill.addClassName("gt-bar-fill");
        fill.getStyle().set("width", oneDecimal(Math.max(0, Math.min(100, result.percentage()))) + "%");

        Div track = new Div(fill);
        track.addClassName("gt-bar-track");

        Span detail = new Span("Total " + oneDecimal(result.total()) + " | Avg " + oneDecimal(result.average()));
        detail.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)");

        Div barAndDetail = new Div(track, detail);
        barAndDetail.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "4px")
                .set("width", "100%");

        HorizontalLayout row = new HorizontalLayout(percentage, barAndDetail);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        return row;
    }

    // ------------------------------------------------------------------
    // Row actions
    // ------------------------------------------------------------------

    private HorizontalLayout actionButtons(StudentResult result) {
        Student student = result.student();

        Button profile = iconButton(VaadinIcon.USER, "Profile");
        profile.addClickListener(e -> getUI().ifPresent(ui ->
                ui.navigate(StudentProfileView.class, student.getStudentId())));

        Button marks = iconButton(VaadinIcon.CLIPBOARD_TEXT, "Marks");
        marks.addClickListener(e -> getUI().ifPresent(ui ->
                ui.navigate("grades", QueryParameters.simple(
                        Map.of("student", student.getStudentId())))));

        Button edit = iconButton(VaadinIcon.EDIT, "Edit");
        edit.addClickListener(e ->
                new StudentFormDialog(studentService, student, this::refresh).open());

        Button delete = iconButton(VaadinIcon.TRASH, "Delete");
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        delete.addClickListener(e -> confirmDelete(student));

        HorizontalLayout actions = new HorizontalLayout(profile, marks, edit, delete);
        actions.setSpacing(false);
        actions.setPadding(false);
        return actions;
    }

    private static Button iconButton(VaadinIcon icon, String label) {
        Button button = new Button(icon.create());
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ICON);
        button.setAriaLabel(label);
        button.getElement().setAttribute("title", label);
        return button;
    }

    private void confirmDelete(Student student) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete student?");
        dialog.setText("Delete " + student.getStudentName() + " (" + student.getStudentId()
                + ") and all their marks? This cannot be undone.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                studentService.delete(student.getStudentId());
                Notification ok = Notification.show("Student deleted.", 3000,
                        Notification.Position.BOTTOM_START);
                ok.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalArgumentException ex) {
                Notification error = Notification.show(ex.getMessage(), 4000,
                        Notification.Position.MIDDLE);
                error.addThemeVariants(NotificationVariant.LUMO_ERROR);
            } catch (RuntimeException ex) {
                Notification error = Notification.show(
                        "Could not delete the student. Please try again.", 4000,
                        Notification.Position.MIDDLE);
                error.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
            refresh();
        });
        dialog.open();
    }

    // ------------------------------------------------------------------
    // Data and filters
    // ------------------------------------------------------------------

    private void refresh() {
        allResults = gradeService.getAllResults();

        marksByStudentId = new HashMap<>();
        for (StudentResult result : allResults) {
            String id = result.student().getStudentId();
            marksByStudentId.put(normalize(id), gradeService.findByStudent(id));
        }

        refreshSubjectOptions();
        applyFilter();
    }

    private void refreshSubjectOptions() {
        List<String> subjects = new ArrayList<>();

        for (String subject : gradeService.subjectNames()) {
            if (subject != null && !subject.isBlank()) {
                subjects.add(subject.trim());
            }
        }

        for (List<Grade> grades : marksByStudentId.values()) {
            for (Grade grade : grades) {
                String subject = grade.getSubjectName();
                if (subject != null && !subject.isBlank()
                        && subjects.stream().noneMatch(s -> s.equalsIgnoreCase(subject))) {
                    subjects.add(subject.trim());
                }
            }
        }

        subjects.sort(String.CASE_INSENSITIVE_ORDER);
        subjectFilter.setItems(subjects);
    }

    private void applyFilter() {
        String q = searchField.getValue() == null
                ? ""
                : searchField.getValue().trim().toLowerCase(Locale.ROOT);

        List<StudentResult> shown = allResults.stream()
                .filter(result -> matchesSearch(result, q))
                .filter(this::matchesSubjectAndMarks)
                .filter(this::matchesPercentage)
                .filter(this::matchesGrade)
                .filter(this::matchesStatus)
                .toList();

        shownResults = shown;
        grid.deselectAll();
        grid.setItems(shown);
        updateSelectionBar();
        updateCountLabel(shown);
    }

    private boolean matchesSearch(StudentResult result, String q) {
        if (q.isBlank()) {
            return true;
        }

        Student student = result.student();
        return student.getStudentId().toLowerCase(Locale.ROOT).contains(q)
                || student.getStudentName().toLowerCase(Locale.ROOT).contains(q);
    }

    private boolean matchesSubjectAndMarks(StudentResult result) {
        String selectedSubject = subjectFilter.getValue();

        if (selectedSubject == null || selectedSubject.isBlank()) {
            return true;
        }

        List<Grade> grades = marksByStudentId.getOrDefault(
                normalize(result.student().getStudentId()), List.of());

        List<Grade> subjectGrades = grades.stream()
                .filter(grade -> grade.getSubjectName() != null
                        && grade.getSubjectName().equalsIgnoreCase(selectedSubject))
                .toList();

        if (subjectGrades.isEmpty()) {
            return false;
        }

        String condition = marksCondition.getValue();
        if (condition == null || ExportFilter.MARK_ANY.equals(condition)) {
            return true;
        }

        return subjectGrades.stream().anyMatch(grade -> matchesMarksCondition(grade.getMarks(), condition));
    }

    private boolean matchesMarksCondition(double marks, String condition) {
        Double value = markValue.getValue();
        Double min = markMin.getValue();
        Double max = markMax.getValue();

        return switch (condition) {
            case ExportFilter.MARK_GTE -> value == null || marks >= value;
            case ExportFilter.MARK_LTE -> value == null || marks <= value;
            case ExportFilter.MARK_EQ -> value == null || Math.abs(marks - value) < 0.0001;
            case ExportFilter.MARK_BETWEEN -> {
                boolean okMin = min == null || marks >= min;
                boolean okMax = max == null || marks <= max;
                yield okMin && okMax;
            }
            default -> true;
        };
    }

    private boolean matchesPercentage(StudentResult result) {
        Double min = percentageMin.getValue();
        Double max = percentageMax.getValue();

        if (min == null && max == null) {
            return true;
        }

        if (!result.hasMarks()) {
            return false;
        }

        boolean okMin = min == null || result.percentage() >= min;
        boolean okMax = max == null || result.percentage() <= max;
        return okMin && okMax;
    }

    private boolean matchesGrade(StudentResult result) {
        Set<String> grades = gradeFilter.getValue();
        return grades == null || grades.isEmpty() || grades.contains(result.grade());
    }

    private boolean matchesStatus(StudentResult result) {
        String status = statusFilter.getValue();

        if (status == null || ANY.equals(status)) {
            return true;
        }

        if ("No marks".equals(status)) {
            return !result.hasMarks();
        }

        return status.equalsIgnoreCase(result.status());
    }

    private void updateCountLabel(List<StudentResult> shown) {
        if (allResults.isEmpty()) {
            countLabel.setText("No students yet. Click \"Add student\" to create the first one.");
        } else if (shown.isEmpty()) {
            countLabel.setText("No students match the current filters.");
        } else {
            long withMarks = allResults.stream().filter(StudentResult::hasMarks).count();
            long filteredWithMarks = shown.stream().filter(StudentResult::hasMarks).count();

            countLabel.setText("Showing " + shown.size() + " of " + allResults.size()
                    + " students | " + filteredWithMarks + " shown with marks"
                    + " | " + withMarks + " total with marks recorded");
        }

        countLabel.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");
    }

    private void clearFilters() {
        searchField.clear();
        subjectFilter.clear();
        marksCondition.setValue(ExportFilter.MARK_ANY);
        markValue.clear();
        markMin.clear();
        markMax.clear();
        percentageMin.clear();
        percentageMax.clear();
        gradeFilter.clear();
        statusFilter.setValue(ANY);
        updateMarkFieldsVisibility();
        applyFilter();
    }

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------

    private static Span badge(String text, String theme) {
        Span span = new Span(text);
        span.getElement().getThemeList().add(theme);
        span.getStyle().set("font-weight", "700");
        return span;
    }

    private static String gradeTheme(String grade) {
        return switch (grade) {
            case "A+", "A" -> "badge success";
            case "B+", "B" -> "badge";
            case "C", "D" -> "badge contrast";
            case "F" -> "badge error";
            default -> "badge contrast";
        };
    }

    private static String statusTheme(StudentResult r) {
        if (!r.hasMarks()) {
            return "badge contrast";
        }
        return r.isPass() ? "badge success" : "badge error";
    }

    private static int gradeSortIndex(String grade) {
        int index = GradeService.GRADE_ORDER.indexOf(grade);
        return index >= 0 ? index : GradeService.GRADE_ORDER.size();
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");
        String first = parts.length > 0 && !parts[0].isEmpty() ? parts[0].substring(0, 1) : "";
        String second = parts.length > 1 && !parts[1].isEmpty() ? parts[1].substring(0, 1) : "";

        if (second.isBlank() && parts[0].length() > 1) {
            second = parts[0].substring(1, 2);
        }

        return (first + second).toUpperCase(Locale.ROOT);
    }

    private static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
