package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.config.DemoDataSeeder;
import com.aniketh.gradetracker.model.UserSubject;
import com.aniketh.gradetracker.service.CurrentUserService;
import com.aniketh.gradetracker.service.StudentService;
import com.aniketh.gradetracker.service.SubjectService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Settings page: manage your subject list and account data.
 *
 * Subjects: add, delete (marks are kept, only the dropdown entry is removed).
 * Account: load sample data (only if no students exist), reset all data.
 */
@Route(value = "settings", layout = MainLayout.class)
@PageTitle("Settings | Student Grade Tracker")
@PermitAll
public class SettingsView extends VerticalLayout {

    private static final Logger log = LoggerFactory.getLogger(SettingsView.class);

    private final SubjectService    subjectService;
    private final StudentService    studentService;
    private final DemoDataSeeder    demoDataSeeder;
    private final CurrentUserService currentUserService;

    private final TextField          subjectField = new TextField();
    private final Button             addButton    = new Button("Add");
    private final Grid<UserSubject>  subjectGrid  = new Grid<>(UserSubject.class, false);
    private final HorizontalLayout   subjectSelectionBar = new HorizontalLayout();
    private final Span               subjectSelectionCount = new Span();

    public SettingsView(
            SubjectService subjectService,
            StudentService studentService,
            DemoDataSeeder demoDataSeeder,
            CurrentUserService currentUserService) {
        this.subjectService      = subjectService;
        this.studentService      = studentService;
        this.demoDataSeeder      = demoDataSeeder;
        this.currentUserService  = currentUserService;

        setWidthFull();
        setMaxWidth("860px");
        getStyle().set("margin", "0 auto");
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Settings");
        title.getStyle().set("margin", "0");
        add(title);

        add(buildSubjectsCard());
        add(buildAccountCard());
    }

    // ------------------------------------------------------------------
    // Subjects card
    // ------------------------------------------------------------------

    private Div buildSubjectsCard() {
        H3 heading = new H3("My Subjects");
        heading.getStyle().set("margin", "0 0 var(--lumo-space-xs) 0");

        Paragraph hint = new Paragraph(
                "These subjects appear in the grade entry dropdown. "
                        + "Deleting a subject only removes it from this list. "
                        + "Existing marks for that subject are kept.");
        hint.getStyle()
                .set("margin", "0 0 var(--lumo-space-m) 0")
                .set("color", "var(--lumo-secondary-text-color)");

        subjectField.setPlaceholder("New subject name");
        subjectField.setWidth("260px");
        subjectField.setMaxLength(60);
        subjectField.addKeyPressListener(Key.ENTER, e -> addSubject());

        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        addButton.addClickListener(e -> addSubject());

        HorizontalLayout addRow = new HorizontalLayout(subjectField, addButton);
        addRow.setAlignItems(FlexComponent.Alignment.END);
        addRow.setSpacing(true);

        buildSubjectGrid();
        refreshSubjectGrid();

        VerticalLayout content = new VerticalLayout(
                heading, hint, addRow, buildSubjectSelectionBar(), subjectGrid);
        content.setPadding(false);
        content.setSpacing(true);

        Div card = new Div(content);
        styleCard(card);
        return card;
    }

    private HorizontalLayout buildSubjectSelectionBar() {
        subjectSelectionCount.getStyle()
                .set("font-weight", "700")
                .set("font-size", "var(--lumo-font-size-s)");

        Button deleteSelected = new Button("Delete selected", VaadinIcon.TRASH.create());
        deleteSelected.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR,
                ButtonVariant.LUMO_SMALL);
        deleteSelected.addClickListener(e -> confirmDeleteSelectedSubjects());

        Button clearBtn = new Button("Clear", e -> subjectGrid.deselectAll());
        clearBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        subjectSelectionBar.add(subjectSelectionCount, deleteSelected, clearBtn);
        subjectSelectionBar.setWidthFull();
        subjectSelectionBar.setAlignItems(FlexComponent.Alignment.CENTER);
        subjectSelectionBar.expand(subjectSelectionCount);
        subjectSelectionBar.setSpacing(true);
        subjectSelectionBar.setVisible(false);
        subjectSelectionBar.getStyle()
                .set("padding", "var(--lumo-space-xs) var(--lumo-space-s)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("background", "var(--lumo-contrast-5pct)");
        return subjectSelectionBar;
    }

    private void updateSubjectSelectionBar() {
        int count = subjectGrid.getSelectedItems().size();
        subjectSelectionBar.setVisible(count > 0);
        if (count > 0) {
            subjectSelectionCount.setText(count + " selected");
        }
    }

    private void buildSubjectGrid() {
        subjectGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        subjectGrid.setMaxHeight("320px");
        subjectGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        subjectGrid.addSelectionListener(e -> updateSubjectSelectionBar());

        subjectGrid.addColumn(UserSubject::getDisplayName)
                .setHeader("Subject")
                .setSortable(true)
                .setFlexGrow(1);

        subjectGrid.addComponentColumn(subject -> {
            Button del = new Button(VaadinIcon.TRASH.create());
            del.addThemeVariants(
                    ButtonVariant.LUMO_TERTIARY_INLINE,
                    ButtonVariant.LUMO_ICON,
                    ButtonVariant.LUMO_ERROR);
            del.setAriaLabel("Delete");
            del.addClickListener(e -> confirmDeleteSubject(subject));
            return del;
        }).setAutoWidth(true).setFlexGrow(0);
    }

    private void addSubject() {
        String name = subjectField.getValue();
        try {
            subjectService.addSubject(name);
            subjectField.clear();
            subjectField.focus();
            refreshSubjectGrid();
            success("Subject \"" + name.trim() + "\" added.");
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
        }
    }

    private void confirmDeleteSubject(UserSubject subject) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete subject?");
        dialog.setText("Remove \"" + subject.getDisplayName()
                + "\" from your subject list? "
                + "Existing marks for this subject will not be deleted.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                subjectService.deleteSubject(subject.getId());
                refreshSubjectGrid();
                success("\"" + subject.getDisplayName() + "\" removed from subject list.");
            } catch (IllegalArgumentException ex) {
                error(ex.getMessage());
            }
        });
        dialog.open();
    }

    private void confirmDeleteSelectedSubjects() {
        Set<UserSubject> selected = new LinkedHashSet<>(subjectGrid.getSelectedItems());
        if (selected.isEmpty()) {
            return;
        }

        String names = selected.stream()
                .map(UserSubject::getDisplayName)
                .collect(Collectors.joining(", "));
        List<Long> ids = selected.stream()
                .map(UserSubject::getId)
                .filter(Objects::nonNull)
                .toList();

        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete " + selected.size()
                + (selected.size() == 1 ? " subject?" : " subjects?"));
        dialog.setText("Remove " + names + " from your subject list? "
                + "Existing marks for these subjects will not be deleted.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                int deleted = subjectService.deleteSubjects(ids);
                refreshSubjectGrid();
                success(deleted + (deleted == 1 ? " subject" : " subjects")
                        + " removed from subject list.");
            } catch (RuntimeException ex) {
                error("Could not delete selected subjects. Please try again.");
            }
        });
        dialog.open();
    }

    private void refreshSubjectGrid() {
        subjectGrid.deselectAll();
        List<UserSubject> subjects = subjectService.findAllForCurrentUser();
        subjectGrid.setItems(subjects);
        subjectGrid.setHeight(subjects.isEmpty() ? "80px"
                : Math.min(60 + subjects.size() * 44, 320) + "px");
        updateSubjectSelectionBar();
    }

    // ------------------------------------------------------------------
    // Account card
    // ------------------------------------------------------------------

    private Div buildAccountCard() {
        H3 heading = new H3("Account");
        heading.getStyle().set("margin", "0 0 var(--lumo-space-m) 0");

        String email = "";
        String name  = "";
        try {
            var user = currentUserService.getCurrentUser();
            email = user.getEmail();
            name  = user.getFullName() != null ? user.getFullName() : "";
        } catch (Exception ex) {
            log.warn("Could not load current user details for settings card: {}", ex.getMessage());
        }

        Span nameSpan  = new Span("Name: " + name);
        Span emailSpan = new Span("Email: " + email);
        nameSpan.getStyle().set("color", "var(--lumo-secondary-text-color)");
        emailSpan.getStyle().set("color", "var(--lumo-secondary-text-color)");

        Button loadSampleButton = new Button(
                "Load sample data", VaadinIcon.DOWNLOAD.create());
        loadSampleButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        loadSampleButton.addClickListener(e -> loadSampleData(loadSampleButton));

        // Show or hide based on whether the user already has students
        loadSampleButton.setVisible(studentService.count() == 0);

        Button resetButton = new Button(
                "Reset all my data", VaadinIcon.TRASH.create());
        resetButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
        resetButton.addClickListener(e -> confirmReset(loadSampleButton));

        HorizontalLayout actions = new HorizontalLayout(loadSampleButton, resetButton);
        actions.setSpacing(true);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);

        Paragraph resetHint = new Paragraph(
                "Reset deletes all your students, marks and subject list. "
                        + "This cannot be undone.");
        resetHint.getStyle()
                .set("margin", "0")
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-error-color)");

        VerticalLayout content = new VerticalLayout(
                heading, nameSpan, emailSpan, actions, resetHint);
        content.setPadding(false);
        content.setSpacing(true);

        Div card = new Div(content);
        styleCard(card);
        return card;
    }

    private void loadSampleData(Button loadSampleButton) {
        try {
            DemoDataSeeder.SeedResult result = demoDataSeeder.seedForCurrentUser();
            if (result.seeded()) {
                success("Sample data loaded: " + result.studentsCreated()
                        + " students with marks.");
                loadSampleButton.setVisible(false);
                UI.getCurrent().navigate("");
            } else {
                info("Your account already has students. "
                        + "Sample data was not loaded.");
            }
        } catch (Exception ex) {
            error("Could not load sample data. Please try again.");
        }
    }

    private void confirmReset(Button loadSampleButton) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Reset all data?");
        dialog.setText(
                "This will permanently delete all your students, marks and your subject list. "
                        + "This cannot be undone.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Yes, delete everything");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                long deleted = studentService.deleteAllOfCurrentUser();
                subjectService.deleteAllForCurrentUser();
                success("Reset complete. " + deleted
                        + " students and all their marks deleted.");
                loadSampleButton.setVisible(true);
                UI.getCurrent().navigate("");
            } catch (Exception ex) {
                error("Reset failed. Please try again.");
            }
        });
        dialog.open();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void styleCard(Div card) {
        card.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-shadow", "var(--lumo-box-shadow-xs)")
                .set("padding", "var(--lumo-space-l)")
                .set("width", "100%")
                .set("box-sizing", "border-box");
    }

    private static void success(String text) {
        Notification n = Notification.show(text, 3500, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private static void error(String text) {
        Notification n = Notification.show(
                text == null ? "Something went wrong." : text,
                5000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    private static void info(String text) {
        Notification n = Notification.show(text, 4000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_CONTRAST);
    }
}
