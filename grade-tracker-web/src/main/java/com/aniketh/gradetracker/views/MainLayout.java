package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.service.StudentService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;

/**
 * Page frame of the whole app: left menu, top bar, quick "Add student" button
 * (works from any page) and the dark/light switch.
 * Every view uses it with @Route(value = "...", layout = MainLayout.class).
 */
public class MainLayout extends AppLayout {

    private static final String APP_NAME = "Student Grade Tracker";
    private static final String APP_VERSION = "v1.0.0";
    private static final String THEME_KEY = "gt-theme";

    private final StudentService studentService;
    private final Button themeButton = new Button();

    public MainLayout(StudentService studentService) {
        this.studentService = studentService;
        setPrimarySection(Section.DRAWER);
        addDrawerContent();
        addHeaderContent();
        updateThemeIcon(false);
    }

    // ------------------------------------------------------------------
    // Left side menu
    // ------------------------------------------------------------------

    private void addDrawerContent() {
        Icon logo = VaadinIcon.ACADEMY_CAP.create();
        logo.setSize("26px");
        logo.getStyle().set("color", "var(--lumo-primary-color)");

        Span appName = new Span(APP_NAME);
        appName.getStyle()
                .set("font-size", "var(--lumo-font-size-l)")
                .set("font-weight", "700");

        HorizontalLayout brand = new HorizontalLayout(logo, appName);
        brand.setAlignItems(FlexComponent.Alignment.CENTER);
        brand.setSpacing(true);
        brand.getStyle()
                .set("padding", "var(--lumo-space-m)")
                .set("border-bottom", "1px solid var(--lumo-contrast-10pct)");

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Dashboard", "", VaadinIcon.DASHBOARD.create()));
        nav.addItem(new SideNavItem("Students", "students", VaadinIcon.USERS.create()));
        nav.addItem(new SideNavItem("Grades", "grades", VaadinIcon.CLIPBOARD_TEXT.create()));
        nav.addItem(new SideNavItem("Leaderboard", "leaderboard", VaadinIcon.TROPHY.create()));
        nav.addItem(new SideNavItem("Analytics", "analytics", VaadinIcon.CHART.create()));

        Scroller scroller = new Scroller(nav);
        scroller.getStyle().set("padding", "var(--lumo-space-s)");

        Span footerText = new Span("Academic Performance Management System " + APP_VERSION);
        footerText.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)");

        Div footer = new Div(footerText);
        footer.getStyle().set("padding", "var(--lumo-space-m)");

        VerticalLayout drawer = new VerticalLayout(brand, scroller, footer);
        drawer.setPadding(false);
        drawer.setSpacing(false);
        drawer.setSizeFull();
        drawer.setFlexGrow(1, scroller);

        addToDrawer(drawer);
    }

    // ------------------------------------------------------------------
    // Top bar
    // ------------------------------------------------------------------

    private void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Open or close menu");

        H1 title = new H1(APP_NAME);
        title.getStyle()
                .set("font-size", "var(--lumo-font-size-l)")
                .set("margin", "0");

        Button quickAdd = new Button("Add student", VaadinIcon.PLUS.create());
        quickAdd.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        quickAdd.addClickListener(e -> new StudentFormDialog(studentService, null,
                () -> UI.getCurrent().getPage().reload()).open());

        themeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        themeButton.setAriaLabel("Switch dark or light theme");
        themeButton.addClickListener(e -> toggleTheme());

        HorizontalLayout header = new HorizontalLayout(toggle, title, quickAdd, themeButton);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(title);
        header.setSpacing(true);
        header.getStyle().set("padding-right", "var(--lumo-space-m)");

        addToNavbar(header);
    }

    // ------------------------------------------------------------------
    // Dark / light theme (remembered in the browser)
    // ------------------------------------------------------------------

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        getElement().executeJs(
                "const dark = localStorage.getItem($0) === 'dark';"
                        + "if (dark) { document.documentElement.setAttribute('theme', 'dark'); }"
                        + "return dark;", THEME_KEY)
                .then(Boolean.class, this::updateThemeIcon);
    }

    private void toggleTheme() {
        getElement().executeJs(
                "const root = document.documentElement;"
                        + "const dark = root.getAttribute('theme') !== 'dark';"
                        + "if (dark) { root.setAttribute('theme', 'dark'); }"
                        + "else { root.removeAttribute('theme'); }"
                        + "localStorage.setItem($0, dark ? 'dark' : 'light');"
                        + "return dark;", THEME_KEY)
                .then(Boolean.class, this::updateThemeIcon);
    }

    private void updateThemeIcon(Boolean dark) {
        themeButton.setIcon(Boolean.TRUE.equals(dark)
                ? VaadinIcon.SUN_O.create()
                : VaadinIcon.MOON_O.create());
    }
}
