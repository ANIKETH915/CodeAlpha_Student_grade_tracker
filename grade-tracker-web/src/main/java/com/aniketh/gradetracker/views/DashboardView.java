package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.service.GradeService;
import com.aniketh.gradetracker.service.GradeService.DashboardStats;
import com.aniketh.gradetracker.service.GradeService.StudentResult;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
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

import java.util.Locale;
import java.util.Map;

/**
 * Home page: a gradient hero with the headline numbers, a pass-rate ring,
 * grade distribution, subject averages and the top performer.
 * Every number is computed fresh by GradeService, nothing is cached here.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | Student Grade Tracker")
@PermitAll
public class DashboardView extends VerticalLayout {

    public DashboardView(GradeService gradeService) {
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        addClassName("gt-animate");

        DashboardStats stats = gradeService.getDashboardStats();

        add(hero(stats));

        if (stats.totalStudents() == 0) {
            add(emptyState());
            return;
        }

        add(statCards(stats));

        Div panels = new Div(
                panel("Pass rate", passRingPanel(stats)),
                panel("Grade distribution", gradeDistribution(stats)),
                panel("Average marks per subject", subjectAverages(stats)),
                panel("Top performer", topPerformer(stats.topPerformer())));
        panels.setWidthFull();
        panels.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "var(--lumo-space-m)");
        add(panels);
    }

    // ------------------------------------------------------------------
    // Hero
    // ------------------------------------------------------------------

    private Component hero(DashboardStats s) {
        H2 title = new H2("Welcome back");
        Span sub = new Span(s.totalStudents() == 0
                ? "Add your first student to start tracking results."
                : s.studentsWithMarks() + " of " + s.totalStudents()
                        + " students have marks recorded. Class average is " + percent(s.classAverage()) + ".");
        sub.addClassName("gt-hero-sub");

        VerticalLayout text = new VerticalLayout(title, sub);
        text.setPadding(false);
        text.setSpacing(false);

        Icon icon = VaadinIcon.ACADEMY_CAP.create();
        icon.setSize("46px");
        icon.getStyle().set("color", "rgba(255,255,255,0.9)");

        HorizontalLayout hero = new HorizontalLayout(text, icon);
        hero.setWidthFull();
        hero.setAlignItems(FlexComponent.Alignment.CENTER);
        hero.expand(text);
        hero.addClassName("gt-hero");
        return hero;
    }

    // ------------------------------------------------------------------
    // Empty state
    // ------------------------------------------------------------------

    private Component emptyState() {
        Icon icon = VaadinIcon.USERS.create();
        icon.setSize("40px");
        icon.getStyle().set("color", "var(--lumo-primary-color)");

        Paragraph text = new Paragraph("No students yet. Add your first student to see the numbers here.");
        Anchor link = new Anchor("students", "Go to Students");
        link.getElement().getThemeList().add("button primary");

        VerticalLayout box = new VerticalLayout(icon, text, link);
        box.setAlignItems(FlexComponent.Alignment.CENTER);
        box.addClassName("gt-card");
        box.getStyle().set("text-align", "center").set("padding", "var(--lumo-space-xl)");
        return box;
    }

    // ------------------------------------------------------------------
    // Stat cards
    // ------------------------------------------------------------------

    private Component statCards(DashboardStats s) {
        Div grid = new Div(
                card("Total students", String.valueOf(s.totalStudents()), VaadinIcon.USERS,
                        "linear-gradient(135deg, hsl(243,75%,59%), hsl(265,80%,62%))"),
                card("With marks", String.valueOf(s.studentsWithMarks()), VaadinIcon.CLIPBOARD_TEXT,
                        "linear-gradient(135deg, hsl(200,85%,50%), hsl(190,85%,50%))"),
                card("Pass rate", percent(s.passRate()), VaadinIcon.TROPHY,
                        "linear-gradient(135deg, hsl(160,84%,39%), hsl(150,80%,45%))"),
                card("Class average", percent(s.classAverage()), VaadinIcon.CHART,
                        "linear-gradient(135deg, hsl(38,92%,50%), hsl(28,90%,55%))"),
                card("Passed", String.valueOf(s.passCount()), VaadinIcon.CHECK_CIRCLE,
                        "linear-gradient(135deg, hsl(160,84%,39%), hsl(150,80%,45%))"),
                card("Failed", String.valueOf(s.failCount()), VaadinIcon.CLOSE_CIRCLE,
                        "linear-gradient(135deg, hsl(0,84%,60%), hsl(350,80%,55%))"));
        grid.setWidthFull();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(170px, 1fr))")
                .set("gap", "var(--lumo-space-m)");
        return grid;
    }

    private Component card(String label, String value, VaadinIcon vaadinIcon, String accentGradient) {
        Icon icon = vaadinIcon.create();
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
        card.getStyle().set("--gt-accent", accentGradient).set("gap", "var(--lumo-space-xs)");
        return card;
    }

    // ------------------------------------------------------------------
    // Panels
    // ------------------------------------------------------------------

    private Component panel(String heading, Component content) {
        H3 h = new H3(heading);
        h.getStyle()
                .set("margin", "0 0 var(--lumo-space-m) 0")
                .set("font-size", "var(--lumo-font-size-l)");

        VerticalLayout panel = new VerticalLayout(h, content);
        panel.setPadding(false);
        panel.setSpacing(false);
        panel.addClassName("gt-card");
        return panel;
    }

    /** SVG ring: how much of the class has passed, in one glance. */
    private Component passRingPanel(DashboardStats s) {
        if (s.studentsWithMarks() == 0) {
            return note("No marks entered yet.");
        }
        double pct = Math.max(0, Math.min(100, s.passRate()));
        double radius = 54;
        double circumference = 2 * Math.PI * radius;
        double dash = circumference * pct / 100.0;

        String svg = String.format(Locale.ROOT, """
                <svg width="140" height="140" viewBox="0 0 140 140" style="display:block;margin:0 auto">
                  <circle cx="70" cy="70" r="%.1f" fill="none" stroke="var(--lumo-contrast-10pct)" stroke-width="14"/>
                  <circle cx="70" cy="70" r="%.1f" fill="none" stroke="url(#gtRingGradient)" stroke-width="14"
                          stroke-linecap="round" stroke-dasharray="%.1f %.1f"
                          transform="rotate(-90 70 70)"/>
                  <defs>
                    <linearGradient id="gtRingGradient" x1="0%%" y1="0%%" x2="100%%" y2="100%%">
                      <stop offset="0%%" stop-color="hsl(160,84%%,39%%)"/>
                      <stop offset="100%%" stop-color="hsl(190,85%%,50%%)"/>
                    </linearGradient>
                  </defs>
                </svg>
                """, radius, radius, dash, circumference - dash);

        Div ringBox = new Div(new Html("<div>" + svg + "</div>"));
        ringBox.getStyle().set("position", "relative");

        Span centerText = new Span(percent(pct));
        centerText.getStyle()
                .set("position", "absolute")
                .set("top", "50%")
                .set("left", "50%")
                .set("transform", "translate(-50%, -50%)")
                .set("font-size", "var(--lumo-font-size-xl)")
                .set("font-weight", "800");

        Div stacked = new Div(ringBox, centerText);
        stacked.getStyle().set("position", "relative").set("width", "fit-content").set("margin", "0 auto");

        Span caption = new Span(s.passCount() + " passed, " + s.failCount() + " failed");
        caption.getStyle()
                .set("display", "block")
                .set("text-align", "center")
                .set("margin-top", "var(--lumo-space-s)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        VerticalLayout box = new VerticalLayout(stacked, caption);
        box.setPadding(false);
        box.setSpacing(false);
        box.setAlignItems(FlexComponent.Alignment.CENTER);
        return box;
    }

    private Component gradeDistribution(DashboardStats s) {
        VerticalLayout box = boxColumn();
        if (s.studentsWithMarks() == 0) {
            box.add(note("No marks entered yet."));
            return box;
        }
        for (Map.Entry<String, Long> e : s.gradeDistribution().entrySet()) {
            double share = e.getValue() * 100.0 / s.studentsWithMarks();
            box.add(barRow(e.getKey(), String.valueOf(e.getValue()), share));
        }
        return box;
    }

    private Component subjectAverages(DashboardStats s) {
        VerticalLayout box = boxColumn();
        if (s.subjectAverages().isEmpty()) {
            box.add(note("No marks entered yet."));
            return box;
        }
        for (Map.Entry<String, Double> e : s.subjectAverages().entrySet()) {
            box.add(barRow(e.getKey(), String.format(Locale.ROOT, "%.1f", e.getValue()), e.getValue()));
        }
        return box;
    }

    private Component topPerformer(StudentResult top) {
        VerticalLayout box = boxColumn();
        if (top == null) {
            box.add(note("No marks entered yet."));
            return box;
        }

        Span avatar = new Span(initials(top.student().getStudentName()));
        avatar.addClassName("gt-avatar");
        avatar.getStyle().set("width", "56px").set("height", "56px").set("font-size", "1.1rem");

        Span name = new Span(top.student().getStudentName());
        name.getStyle().set("font-size", "var(--lumo-font-size-xl)").set("font-weight", "700");

        Span id = new Span("ID: " + top.student().getStudentId());
        id.getStyle().set("font-size", "var(--lumo-font-size-s)").set("color", "var(--lumo-secondary-text-color)");

        HorizontalLayout head = new HorizontalLayout(avatar, new VerticalLayout(name, id));
        head.setAlignItems(FlexComponent.Alignment.CENTER);
        ((VerticalLayout) head.getComponentAt(1)).setPadding(false);
        ((VerticalLayout) head.getComponentAt(1)).setSpacing(false);

        Span score = new Span(percent(top.percentage()) + "   Grade " + top.grade());
        score.addClassName("gt-gradient-text");
        score.getStyle().set("font-size", "var(--lumo-font-size-xl)");

        Span detail = new Span(String.format(Locale.ROOT, "Total %.1f  |  Highest %.1f  |  Lowest %.1f",
                top.total(), top.highest(), top.lowest()));
        detail.getStyle().set("font-size", "var(--lumo-font-size-s)").set("color", "var(--lumo-secondary-text-color)");

        box.add(head, score, detail);
        return box;
    }

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------

    private Component barRow(String label, String valueText, double percent) {
        double width = Math.max(0, Math.min(100, percent));

        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("width", "110px").set("flex-shrink", "0")
                .set("overflow", "hidden").set("text-overflow", "ellipsis").set("white-space", "nowrap")
                .set("font-size", "var(--lumo-font-size-s)");

        Div fill = new Div();
        fill.addClassName("gt-bar-fill");
        fill.getStyle().set("width", String.format(Locale.ROOT, "%.1f%%", width));

        Div track = new Div(fill);
        track.addClassName("gt-bar-track");

        Span valueSpan = new Span(valueText);
        valueSpan.getStyle()
                .set("width", "48px").set("flex-shrink", "0").set("text-align", "right")
                .set("font-weight", "600").set("font-size", "var(--lumo-font-size-s)");

        HorizontalLayout row = new HorizontalLayout(labelSpan, track, valueSpan);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setSpacing(true);
        return row;
    }

    private static Span note(String text) {
        Span span = new Span(text);
        span.getStyle().set("color", "var(--lumo-secondary-text-color)");
        return span;
    }

    private static VerticalLayout boxColumn() {
        VerticalLayout box = new VerticalLayout();
        box.setPadding(false);
        box.setSpacing(true);
        return box;
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String first = parts.length > 0 && !parts[0].isEmpty() ? parts[0].substring(0, 1) : "";
        String second = parts.length > 1 && !parts[1].isEmpty() ? parts[1].substring(0, 1) : "";
        return (first + second).toUpperCase(Locale.ROOT);
    }

    private static String percent(double value) {
        return String.format(Locale.ROOT, "%.1f%%", value);
    }
}
