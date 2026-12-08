package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.SubjectStats;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.List;
import java.util.Locale;

/**
 * One card per subject: average, highest, lowest, pass rate and the top scorer.
 * Built entirely from GradeService.getSubjectStats(), nothing is stored here.
 */
@Route(value = "analytics", layout = MainLayout.class)
@PageTitle("Subject Analytics | Student Grade Tracker")
@PermitAll
public class SubjectAnalyticsView extends VerticalLayout {

    public SubjectAnalyticsView(GradeService gradeService) {
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        addClassName("gt-animate");

        List<SubjectStats> stats = gradeService.getSubjectStats();

        add(hero(stats.size()));

        if (stats.isEmpty()) {
            add(emptyState());
            return;
        }

        Div grid = new Div();
        grid.setWidthFull();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "var(--lumo-space-m)");

        for (SubjectStats s : stats) {
            grid.add(subjectCard(s));
        }
        add(grid);
    }

    // ------------------------------------------------------------------
    // Hero and empty state
    // ------------------------------------------------------------------

    private Component hero(int subjectCount) {
        H2 title = new H2("Subject Analytics");

        Span sub = new Span(subjectCount == 0
                ? "Analytics appear here once marks are entered."
                : subjectCount + " subjects with recorded marks.");
        sub.addClassName("gt-hero-sub");

        VerticalLayout text = new VerticalLayout(title, sub);
        text.setPadding(false);
        text.setSpacing(false);

        Icon icon = VaadinIcon.CHART.create();
        icon.setSize("46px");
        icon.getStyle().set("color", "rgba(255,255,255,0.9)");

        HorizontalLayout hero = new HorizontalLayout(text, icon);
        hero.setWidthFull();
        hero.setAlignItems(FlexComponent.Alignment.CENTER);
        hero.expand(text);
        hero.addClassName("gt-hero");
        return hero;
    }

    private Component emptyState() {
        Icon icon = VaadinIcon.CHART.create();
        icon.setSize("40px");
        icon.getStyle().set("color", "var(--lumo-primary-color)");

        Paragraph text = new Paragraph("No marks entered yet. Add marks to see subject-wise analytics.");
        Anchor link = new Anchor("grades", "Go to Grades");
        link.getElement().getThemeList().add("button primary");

        VerticalLayout box = new VerticalLayout(icon, text, link);
        box.setAlignItems(FlexComponent.Alignment.CENTER);
        box.addClassName("gt-card");
        box.getStyle().set("text-align", "center").set("padding", "var(--lumo-space-xl)");
        return box;
    }

    // ------------------------------------------------------------------
    // Subject card
    // ------------------------------------------------------------------

    private Component subjectCard(SubjectStats s) {
        Icon icon = VaadinIcon.BOOK.create();
        icon.setSize("20px");
        icon.getStyle().set("color", "var(--lumo-primary-color)");

        Span name = new Span(s.subjectName());
        name.getStyle().set("font-size", "var(--lumo-font-size-l)").set("font-weight", "800");

        HorizontalLayout heading = new HorizontalLayout(icon, name);
        heading.setAlignItems(FlexComponent.Alignment.CENTER);
        heading.setSpacing(true);

        Span count = new Span(s.studentCount() + " students evaluated");
        count.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");

        Div numbers = new Div(
                metric("Average", oneDecimal(s.average())),
                metric("Highest", oneDecimal(s.highest())),
                metric("Lowest", oneDecimal(s.lowest())),
                metric("Pass rate", oneDecimal(s.passRate()) + "%"));
        numbers.setWidthFull();
        numbers.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(2, 1fr)")
                .set("gap", "var(--lumo-space-s)")
                .set("margin", "var(--lumo-space-s) 0");

        Div passBarFill = new Div();
        passBarFill.addClassName("gt-bar-fill");
        passBarFill.getStyle().set("width", oneDecimal(Math.max(0, Math.min(100, s.passRate()))) + "%");

        Div passBarTrack = new Div(passBarFill);
        passBarTrack.addClassName("gt-bar-track");
        passBarTrack.setWidthFull();
        passBarTrack.getStyle().set("flex", "none");

        Span passLabel = new Span(s.passCount() + " passed, " + s.failCount() + " failed");
        passLabel.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)");

        VerticalLayout content = new VerticalLayout(
                heading, count, numbers, passBarTrack, passLabel, topScorerRow(s));
        content.setPadding(false);
        content.setSpacing(true);

        Div card = new Div(content);
        card.addClassName("gt-card");
        return card;
    }

    private Component topScorerRow(SubjectStats s) {
        if (s.topScorer() == null) {
            return new Div();
        }
        Student student = s.topScorer();

        Span avatar = new Span(initials(student.getStudentName()));
        avatar.addClassName("gt-avatar");
        avatar.getStyle().set("width", "32px").set("height", "32px").set("font-size", "0.7rem");

        Span label = new Span("Top scorer: " + student.getStudentName()
                + " (" + oneDecimal(s.topScore()) + ")");
        label.getStyle().set("font-size", "var(--lumo-font-size-s)").set("font-weight", "600");

        HorizontalLayout row = new HorizontalLayout(avatar, label);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        row.getStyle()
                .set("background", "var(--gt-gradient-soft)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("padding", "var(--lumo-space-xs) var(--lumo-space-s)");
        return row;
    }

    private Component metric(String label, String value) {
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
                .set("background", "var(--lumo-contrast-5pct)");
        return box;
    }

    // ------------------------------------------------------------------
    // Small helpers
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
