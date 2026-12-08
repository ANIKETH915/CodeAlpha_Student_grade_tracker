package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.aniketh.gradetracker.service.StudentService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Students page: search, add, edit, delete, and a shortcut to a student's marks.
 * Premium UI version: avatar initials, percentage bar, badges and cleaner cards.
 */
@Route(value = "students", layout = MainLayout.class)
@PageTitle("Students | Student Grade Tracker")
public class StudentsView extends VerticalLayout {

    private final StudentService studentService;
    private final GradeService gradeService;

    private final Grid<StudentResult> grid = new Grid<>();
    private final TextField searchField = new TextField();
    private final Span countLabel = new Span();

    private List<StudentResult> allResults = List.of();

    public StudentsView(StudentService studentService, GradeService gradeService) {
        this.studentService = studentService;
        this.gradeService = gradeService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        addClassName("gt-animate");

        add(buildHero(), buildToolbar());
        configureGrid();

        Div gridCard = new Div(grid);
        gridCard.addClassName("gt-card");
        gridCard.setSizeFull();
        gridCard.getStyle().set("padding", "0").set("overflow", "hidden");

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

        Span sub = new Span("Manage student profiles, view ranks and jump straight into marks entry.");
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

        Div hint = new Div(new Span("Tip: use the marks icon to add subjects and scores."));
        hint.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        HorizontalLayout toolbar = new HorizontalLayout(searchField, hint);
        toolbar.setWidthFull();
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);
        toolbar.expand(hint);
        toolbar.addClassName("gt-card");
        return toolbar;
    }

    // ------------------------------------------------------------------
    // Grid
    // ------------------------------------------------------------------

    private void configureGrid() {
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.setSizeFull();
        grid.setMinHeight("360px");
        grid.setSelectionMode(Grid.SelectionMode.NONE);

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
    // Data
    // ------------------------------------------------------------------

    private void refresh() {
        allResults = gradeService.getAllResults();
        applyFilter();
    }

    private void applyFilter() {
        String q = searchField.getValue() == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);

        List<StudentResult> shown = q.isEmpty()
                ? allResults
                : allResults.stream()
                        .filter(r -> r.student().getStudentId().toLowerCase(Locale.ROOT).contains(q)
                                || r.student().getStudentName().toLowerCase(Locale.ROOT).contains(q))
                        .toList();

        grid.setItems(shown);

        if (allResults.isEmpty()) {
            countLabel.setText("No students yet. Click \"Add student\" to create the first one.");
        } else if (shown.isEmpty()) {
            countLabel.setText("No student matches \"" + searchField.getValue().trim() + "\".");
        } else {
            long withMarks = allResults.stream().filter(StudentResult::hasMarks).count();
            countLabel.setText("Showing " + shown.size() + " of " + allResults.size()
                    + " students | " + withMarks + " with marks recorded");
        }

        countLabel.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");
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
}
