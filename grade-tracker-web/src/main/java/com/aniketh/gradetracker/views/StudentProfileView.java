package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Grade;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.PermitAll;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dedicated report page for one student.
 *
 * Route example:
 * /student/CS101
 *
 * Shows:
 * - Student identity
 * - Total, average, percentage, grade, status and rank
 * - Subject-wise marks with progress bars
 * - Overall performance ring
 * - Quick actions to edit marks or return to Students
 */
@Route(value = "student", layout = MainLayout.class)
@PageTitle("Student Profile | Student Grade Tracker")
@PermitAll
public class StudentProfileView extends VerticalLayout implements HasUrlParameter<String> {

    private final GradeService gradeService;

    public StudentProfileView(GradeService gradeService) {
        this.gradeService = gradeService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        addClassName("gt-animate");
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter String studentId) {
        removeAll();

        if (studentId == null || studentId.isBlank()) {
            showNotFound();
            return;
        }

        StudentResult result = gradeService.getResult(studentId.trim()).orElse(null);

        if (result == null) {
            showNotFound();
            return;
        }

        Student student = result.student();
        List<Grade> grades = gradeService.findByStudent(student.getStudentId());

        add(hero(student, result));
        add(summaryGrid(result));

        Component performanceCard = performancePanel(result);
        performanceCard.getElement().getStyle()
                .set("flex", "1 1 min(100%, 300px)")
                .set("min-width", "0")
                .set("box-sizing", "border-box");

        Component marksCard = subjectMarksPanel(student, grades);
        marksCard.getElement().getStyle()
                .set("flex", "2 1 min(100%, 420px)")
                .set("min-width", "0")
                .set("box-sizing", "border-box");

        Div content = new Div(performanceCard, marksCard);
        content.setWidthFull();
        content.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("gap", "var(--lumo-space-m)")
                .set("align-items", "flex-start");

        add(content);
    }

    // ------------------------------------------------------------------
    // Hero
    // ------------------------------------------------------------------

    private Component hero(Student student, StudentResult result) {
        Span avatar = new Span(initials(student.getStudentName()));
        avatar.addClassName("gt-avatar");
        avatar.getStyle()
                .set("width", "72px")
                .set("height", "72px")
                .set("font-size", "1.35rem")
                .set("background", result.hasMarks()
                        ? "var(--gt-gradient)"
                        : "var(--lumo-contrast-30pct)")
                .set("box-shadow", "var(--lumo-box-shadow-s)");

        H2 name = new H2(student.getStudentName());
        name.getStyle().set("margin", "0");

        Span details = new Span(student.getStudentId()
                + "  •  " + result.subjectCount() + " subjects"
                + "  •  " + result.status());
        details.addClassName("gt-hero-sub");

        VerticalLayout titleBlock = new VerticalLayout(name, details);
        titleBlock.setPadding(false);
        titleBlock.setSpacing(false);

        HorizontalLayout identity = new HorizontalLayout(avatar, titleBlock);
        identity.setAlignItems(FlexComponent.Alignment.CENTER);
        identity.setSpacing(true);

        Button editMarks = new Button("Edit marks", VaadinIcon.CLIPBOARD_TEXT.create());
        editMarks.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        editMarks.addClickListener(e -> UI.getCurrent().navigate(
                "grades",
                QueryParameters.simple(Map.of("student", student.getStudentId()))
        ));

        Button back = new Button("Back to students", VaadinIcon.ARROW_LEFT.create());
        back.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        back.addClickListener(e -> UI.getCurrent().navigate("students"));

        HorizontalLayout actions = new HorizontalLayout(editMarks, back);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        actions.setSpacing(true);

        HorizontalLayout hero = new HorizontalLayout(identity, actions);
        hero.setWidthFull();
        hero.setAlignItems(FlexComponent.Alignment.CENTER);
        hero.expand(identity);
        hero.addClassName("gt-hero");

        return hero;
    }

    // ------------------------------------------------------------------
    // Summary cards
    // ------------------------------------------------------------------

    private Component summaryGrid(StudentResult r) {
        Div grid = new Div(
                statCard("Rank", r.hasMarks() ? "#" + r.rank() : "-", VaadinIcon.TROPHY),
                statCard("Percentage", r.hasMarks() ? oneDecimal(r.percentage()) + "%" : "-", VaadinIcon.CHART),
                statCard("Grade", r.grade(), VaadinIcon.STAR),
                statCard("Total", r.hasMarks() ? oneDecimal(r.total()) : "-", VaadinIcon.PLUS_CIRCLE),
                statCard("Average", r.hasMarks() ? oneDecimal(r.average()) : "-", VaadinIcon.CALC),
                statCard("Status", r.status(), r.isPass() ? VaadinIcon.CHECK_CIRCLE : VaadinIcon.CLOSE_CIRCLE)
        );

        grid.setWidthFull();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(150px, 1fr))")
                .set("gap", "var(--lumo-space-m)");

        return grid;
    }

    private Component statCard(String label, String value, VaadinIcon iconType) {
        Icon icon = iconType.create();
        icon.setSize("20px");
        icon.getStyle().set("color", "var(--lumo-secondary-text-color)");

        Span labelSpan = new Span(label);
        labelSpan.addClassName("gt-stat-label");

        HorizontalLayout top = new HorizontalLayout(icon, labelSpan);
        top.setAlignItems(FlexComponent.Alignment.CENTER);
        top.setSpacing(true);

        Span valueSpan = new Span(value);
        valueSpan.addClassName("gt-stat-value");

        VerticalLayout card = new VerticalLayout(top, valueSpan);
        card.setPadding(false);
        card.setSpacing(false);
        card.addClassNames("gt-card", "gt-stat");
        card.getStyle()
                .set("--gt-accent", "var(--gt-gradient)")
                .set("gap", "var(--lumo-space-xs)");

        return card;
    }

    // ------------------------------------------------------------------
    // Performance panel
    // ------------------------------------------------------------------

    private Component performancePanel(StudentResult result) {
        H3 heading = new H3("Overall performance");
        heading.getStyle()
                .set("margin", "0 0 var(--lumo-space-m) 0")
                .set("font-size", "var(--lumo-font-size-l)");

        Component body = result.hasMarks()
                ? performanceRing(result)
                : noMarksMessage();

        Div card = new Div(heading, body);
        card.addClassName("gt-card");

        return card;
    }

    private Component performanceRing(StudentResult r) {
        double pct = Math.max(0, Math.min(100, r.percentage()));
        double radius = 62;
        double circumference = 2 * Math.PI * radius;
        double dash = circumference * pct / 100.0;

        String svg = String.format(Locale.ROOT, """
                <svg width="164" height="164" viewBox="0 0 164 164" style="display:block;margin:0 auto">
                  <circle cx="82" cy="82" r="%.1f" fill="none" stroke="var(--lumo-contrast-10pct)" stroke-width="16"/>
                  <circle cx="82" cy="82" r="%.1f" fill="none" stroke="url(#studentRingGradient)" stroke-width="16"
                          stroke-linecap="round" stroke-dasharray="%.1f %.1f"
                          transform="rotate(-90 82 82)"/>
                  <defs>
                    <linearGradient id="studentRingGradient" x1="0%%" y1="0%%" x2="100%%" y2="100%%">
                      <stop offset="0%%" stop-color="hsl(243,75%%,59%%)"/>
                      <stop offset="100%%" stop-color="hsl(190,85%%,50%%)"/>
                    </linearGradient>
                  </defs>
                </svg>
                """, radius, radius, dash, circumference - dash);

        Div ringBox = new Div(new Html("<div>" + svg + "</div>"));
        ringBox.getStyle().set("position", "relative");

        Span center = new Span(oneDecimal(pct) + "%");
        center.getStyle()
                .set("position", "absolute")
                .set("top", "50%")
                .set("left", "50%")
                .set("transform", "translate(-50%, -50%)")
                .set("font-size", "var(--lumo-font-size-xl)")
                .set("font-weight", "800");

        Div ring = new Div(ringBox, center);
        ring.getStyle()
                .set("position", "relative")
                .set("width", "fit-content")
                .set("margin", "0 auto var(--lumo-space-m)");

        Div detailGrid = new Div(
                miniMetric("Highest", oneDecimal(r.highest())),
                miniMetric("Lowest", oneDecimal(r.lowest())),
                miniMetric("Grade", r.grade()),
                miniMetric("Rank", "#" + r.rank())
        );
        detailGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(2, 1fr)")
                .set("gap", "var(--lumo-space-s)");

        VerticalLayout box = new VerticalLayout(ring, detailGrid);
        box.setPadding(false);
        box.setSpacing(false);
        return box;
    }

    private Component miniMetric(String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("display", "block")
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)");

        Span valueSpan = new Span(value);
        valueSpan.getStyle()
                .set("display", "block")
                .set("font-size", "var(--lumo-font-size-l)")
                .set("font-weight", "800");

        Div box = new Div(labelSpan, valueSpan);
        box.getStyle()
                .set("padding", "var(--lumo-space-s)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("background", "var(--gt-gradient-soft)");
        return box;
    }

    // ------------------------------------------------------------------
    // Subject marks
    // ------------------------------------------------------------------

    private Component subjectMarksPanel(Student student, List<Grade> grades) {
        H3 heading = new H3("Subject marks");
        heading.getStyle()
                .set("margin", "0")
                .set("font-size", "var(--lumo-font-size-l)");

        Span sub = new Span(grades.isEmpty()
                ? "No subject marks have been recorded yet."
                : grades.size() + " subject marks recorded for " + student.getStudentName() + ".");
        sub.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");

        VerticalLayout title = new VerticalLayout(heading, sub);
        title.setPadding(false);
        title.setSpacing(false);

        VerticalLayout rows = new VerticalLayout();
        rows.setPadding(false);
        rows.setSpacing(true);

        grades.stream()
                .sorted(Comparator.comparing(Grade::getSubjectName, String.CASE_INSENSITIVE_ORDER))
                .forEach(g -> rows.add(subjectRow(g)));

        if (grades.isEmpty()) {
            rows.add(noMarksMessage());
        }

        Div card = new Div(title, rows);
        card.addClassName("gt-card");
        card.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "var(--lumo-space-m)");

        return card;
    }

    private Component subjectRow(Grade grade) {
        Span subject = new Span(grade.getSubjectName());
        subject.getStyle()
                .set("font-weight", "700")
                .set("min-width", "120px");

        Span value = new Span(oneDecimal(grade.getMarks()));
        value.getStyle()
                .set("font-weight", "800")
                .set("min-width", "48px")
                .set("text-align", "right");

        Div fill = new Div();
        fill.addClassName("gt-bar-fill");
        fill.getStyle().set("width", oneDecimal(Math.max(0, Math.min(100, grade.getMarks()))) + "%");

        Div track = new Div(fill);
        track.addClassName("gt-bar-track");

        HorizontalLayout row = new HorizontalLayout(subject, track, value);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        row.getStyle()
                .set("padding", "var(--lumo-space-s)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("background", "var(--lumo-contrast-5pct)");

        return row;
    }

    // ------------------------------------------------------------------
    // Empty / not found
    // ------------------------------------------------------------------

    private Component noMarksMessage() {
        Span text = new Span("No marks yet. Add marks to generate a full report.");
        text.getStyle()
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");
        return text;
    }

    private void showNotFound() {
        Icon icon = VaadinIcon.WARNING.create();
        icon.setSize("42px");
        icon.getStyle().set("color", "var(--lumo-error-color)");

        H2 heading = new H2("Student not found");
        heading.getStyle().set("margin", "0");

        Paragraph text = new Paragraph("The student ID in the URL does not exist.");

        RouterLink link = new RouterLink("Back to Students", StudentsView.class);
        link.getElement().getThemeList().add("button primary");

        VerticalLayout box = new VerticalLayout(icon, heading, text, link);
        box.setAlignItems(FlexComponent.Alignment.CENTER);
        box.addClassName("gt-card");
        box.getStyle()
                .set("text-align", "center")
                .set("padding", "var(--lumo-space-xl)");

        add(box);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1
                ? parts[1].substring(0, 1)
                : parts[0].length() > 1 ? parts[0].substring(1, 2) : "";

        return (first + second).toUpperCase(Locale.ROOT);
    }

    private static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
