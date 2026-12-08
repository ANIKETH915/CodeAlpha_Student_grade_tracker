package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Anchor;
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
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Leaderboard: top three on a podium and the full ranking below.
 * Only students who have marks are ranked. Students with the same percentage
 * share a rank (1, 1, 3), exactly as GradeService calculates it.
 */
@Route(value = "leaderboard", layout = MainLayout.class)
@PageTitle("Leaderboard | Student Grade Tracker")
@PermitAll
public class LeaderboardView extends VerticalLayout {

    // Index 0 = first place, 1 = second, 2 = third
    private static final String[] MEDAL_GRADIENTS = {
            "linear-gradient(160deg, hsl(45,95%,60%), hsl(36,92%,48%))",
            "linear-gradient(160deg, hsl(215,16%,78%), hsl(215,14%,58%))",
            "linear-gradient(160deg, hsl(27,68%,58%), hsl(22,62%,42%))"
    };
    private static final int[] PODIUM_HEIGHTS = {150, 115, 90};

    public LeaderboardView(GradeService gradeService) {
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        addClassName("gt-animate");

        List<StudentResult> ranking = gradeService.getRanking();

        add(hero(ranking.size()));

        if (ranking.isEmpty()) {
            add(emptyState());
            return;
        }

        add(podiumCard(ranking));
        add(tableCard(ranking));
    }

    // ------------------------------------------------------------------
    // Hero and empty state
    // ------------------------------------------------------------------

    private Component hero(int rankedCount) {
        H2 title = new H2("Leaderboard");

        Span sub = new Span(rankedCount == 0
                ? "Rankings appear here once students have marks."
                : rankedCount + " ranked students. Rank is based on overall percentage.");
        sub.addClassName("gt-hero-sub");

        VerticalLayout text = new VerticalLayout(title, sub);
        text.setPadding(false);
        text.setSpacing(false);

        Icon icon = VaadinIcon.TROPHY.create();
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
        Icon icon = VaadinIcon.TROPHY.create();
        icon.setSize("40px");
        icon.getStyle().set("color", "var(--lumo-primary-color)");

        Paragraph text = new Paragraph("No ranking yet. Add marks for at least one student.");
        Anchor link = new Anchor("grades", "Go to Grades");
        link.getElement().getThemeList().add("button primary");

        VerticalLayout box = new VerticalLayout(icon, text, link);
        box.setAlignItems(FlexComponent.Alignment.CENTER);
        box.addClassName("gt-card");
        box.getStyle().set("text-align", "center").set("padding", "var(--lumo-space-xl)");
        return box;
    }

    // ------------------------------------------------------------------
    // Podium (2nd, 1st, 3rd from left to right)
    // ------------------------------------------------------------------

    private Component podiumCard(List<StudentResult> ranking) {
        H3 heading = new H3("Top performers");
        heading.getStyle()
                .set("margin", "0 0 var(--lumo-space-m) 0")
                .set("font-size", "var(--lumo-font-size-l)");

        Div podium = new Div();
        podium.setWidthFull();
        podium.getStyle()
                .set("display", "flex")
                .set("align-items", "flex-end")
                .set("justify-content", "center")
                .set("gap", "var(--lumo-space-m)");

        int[] displayOrder = {1, 0, 2};
        for (int index : displayOrder) {
            if (index < ranking.size()) {
                podium.add(podiumColumn(ranking.get(index), index));
            }
        }

        Div card = new Div(heading, podium);
        card.addClassName("gt-card");
        return card;
    }

    private Component podiumColumn(StudentResult result, int index) {
        Student student = result.student();

        Span avatar = new Span(initials(student.getStudentName()));
        avatar.addClassName("gt-avatar");
        avatar.getStyle()
                .set("width", "64px")
                .set("height", "64px")
                .set("font-size", "1.2rem")
                .set("background", MEDAL_GRADIENTS[index])
                .set("box-shadow", "var(--lumo-box-shadow-s)");

        Span name = new Span(student.getStudentName());
        name.getStyle()
                .set("font-weight", "700")
                .set("text-align", "center")
                .set("max-width", "100%")
                .set("overflow", "hidden")
                .set("text-overflow", "ellipsis")
                .set("white-space", "nowrap");

        Span score = new Span(oneDecimal(result.percentage()) + "%  |  " + result.grade());
        score.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");

        Span rankText = new Span("#" + result.rank());
        rankText.getStyle()
                .set("font-size", "2rem")
                .set("font-weight", "800")
                .set("color", "#fff");

        Div block = new Div(rankText);
        block.setWidthFull();
        block.getStyle()
                .set("height", PODIUM_HEIGHTS[index] + "px")
                .set("background", MEDAL_GRADIENTS[index])
                .set("border-radius", "var(--lumo-border-radius-m) var(--lumo-border-radius-m) 0 0")
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("box-shadow", "var(--lumo-box-shadow-xs)");

        Div column = new Div();
        if (index == 0) {
            Icon crown = VaadinIcon.TROPHY.create();
            crown.setSize("26px");
            crown.getStyle().set("color", "hsl(40,95%,50%)");
            column.add(crown);
        }
        column.add(avatar, name, score, block);
        column.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("align-items", "center")
                .set("gap", "6px")
                .set("flex", "1")
                .set("max-width", "220px")
                .set("min-width", "0");
        return column;
    }

    // ------------------------------------------------------------------
    // Full ranking table
    // ------------------------------------------------------------------

    private Component tableCard(List<StudentResult> ranking) {
        Grid<StudentResult> grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.setSelectionMode(Grid.SelectionMode.NONE);
        grid.setWidthFull();

        grid.addComponentColumn(this::rankCell)
                .setHeader("Rank")
                .setSortable(true)
                .setComparator(Comparator.comparingInt(StudentResult::rank))
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addComponentColumn(this::studentCell)
                .setHeader("Student")
                .setSortable(true)
                .setComparator(Comparator.comparing(
                        (StudentResult r) -> r.student().getStudentName(), String.CASE_INSENSITIVE_ORDER))
                .setFlexGrow(1);

        grid.addColumn(r -> String.valueOf(r.subjectCount()))
                .setHeader("Subjects")
                .setSortable(true)
                .setComparator(Comparator.comparingInt(StudentResult::subjectCount))
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addComponentColumn(this::scoreCell)
                .setHeader("Percentage")
                .setSortable(true)
                .setComparator(Comparator.comparingDouble(StudentResult::percentage))
                .setFlexGrow(1);

        grid.addComponentColumn(r -> badge(r.grade(), gradeTheme(r.grade())))
                .setHeader("Grade")
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.addComponentColumn(r -> badge(r.status(), r.isPass() ? "badge success" : "badge error"))
                .setHeader("Status")
                .setAutoWidth(true)
                .setFlexGrow(0);

        grid.setItems(ranking);

        // Small class: show every row. Big class: fixed height with its own scrollbar.
        if (ranking.size() <= 30) {
            grid.setAllRowsVisible(true);
        } else {
            grid.setHeight("600px");
        }

        H3 heading = new H3("Full ranking");
        heading.getStyle()
                .set("margin", "0")
                .set("padding", "var(--lumo-space-m)")
                .set("font-size", "var(--lumo-font-size-l)");

        Div card = new Div(heading, grid);
        card.addClassName("gt-card");
        card.getStyle().set("padding", "0").set("overflow", "hidden");
        return card;
    }

    private Component rankCell(StudentResult result) {
        Span rank = new Span("#" + result.rank());
        rank.getStyle()
                .set("font-weight", "800")
                .set("font-size", "var(--lumo-font-size-l)");
        if (result.rank() <= 3) {
            rank.addClassName("gt-gradient-text");
        }
        return rank;
    }

    private Component studentCell(StudentResult result) {
        Student student = result.student();

        Span avatar = new Span(initials(student.getStudentName()));
        avatar.addClassName("gt-avatar");

        Span name = new Span(student.getStudentName());
        name.getStyle().set("font-weight", "700").set("display", "block");

        Span id = new Span(student.getStudentId());
        id.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("display", "block");

        HorizontalLayout row = new HorizontalLayout(avatar, new Div(name, id));
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        return row;
    }

    private Component scoreCell(StudentResult result) {
        Span percentage = new Span(oneDecimal(result.percentage()) + "%");
        percentage.getStyle().set("font-weight", "800").set("min-width", "58px");

        Div fill = new Div();
        fill.addClassName("gt-bar-fill");
        fill.getStyle().set("width", oneDecimal(Math.max(0, Math.min(100, result.percentage()))) + "%");

        Div track = new Div(fill);
        track.addClassName("gt-bar-track");

        HorizontalLayout row = new HorizontalLayout(percentage, track);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        return row;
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
