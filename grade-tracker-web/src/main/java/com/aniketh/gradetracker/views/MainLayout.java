package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.service.CurrentUserService;
import com.aniketh.gradetracker.service.ExportService;
import com.aniketh.gradetracker.service.StudentService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * App shell: collapsible sidebar (closed by default on desktop too),
 * top bar with export, quick-add, user menu and theme toggle.
 */
public class MainLayout extends AppLayout implements AfterNavigationObserver {

    private static final Logger log = LoggerFactory.getLogger(MainLayout.class);

    private static final String APP_NAME  = "Grade Tracker";
    private static final String APP_VER   = "v2.0";
    private static final String THEME_KEY = "gt-theme";

    private final StudentService         studentService;
    private final ExportService          exportService;
    private final CurrentUserService     currentUserService;
    private final AuthenticationContext  authenticationContext;
    private final Button                 themeButton = new Button();
    private final Map<String, SideNavItem> navItems = new LinkedHashMap<>();

    public MainLayout(StudentService studentService,
                      ExportService exportService,
                      CurrentUserService currentUserService,
                      AuthenticationContext authenticationContext) {
        this.studentService        = studentService;
        this.exportService         = exportService;
        this.currentUserService    = currentUserService;
        this.authenticationContext = authenticationContext;

        setPrimarySection(Section.NAVBAR);   // hamburger in top-bar
        addDrawerContent();
        addHeaderContent();
        updateThemeIcon(false);

        // Sidebar closed by default — user opens it with the hamburger
        setDrawerOpened(false);
    }

    // ------------------------------------------------------------------
    // Drawer (sidebar)
    // ------------------------------------------------------------------

    private void addDrawerContent() {

        // ---- Brand strip at the top of the drawer ----
        Icon logo = VaadinIcon.ACADEMY_CAP.create();
        logo.setSize("22px");
        logo.getStyle().set("color", "#a5b4fc");   // soft indigo

        Span appName = new Span(APP_NAME);
        appName.getStyle()
                .set("font-size", "18px")
                .set("font-weight", "800")
                .set("color", "white")
                .set("letter-spacing", "-0.03em");

        HorizontalLayout brand = new HorizontalLayout(logo, appName);
        brand.setAlignItems(FlexComponent.Alignment.CENTER);
        brand.setSpacing(true);
        brand.getStyle()
                .set("padding", "20px 20px 16px 20px")
                .set("border-bottom", "1px solid rgba(255,255,255,0.10)");

        // ---- Navigation ----
        SideNav nav = new SideNav();
        nav.getStyle().set("padding", "10px 10px 0 10px");

        nav.addItem(navItem("Dashboard",   "",            VaadinIcon.DASHBOARD));
        nav.addItem(navItem("Students",    "students",    VaadinIcon.USERS));
        nav.addItem(navItem("Grades",      "grades",      VaadinIcon.CLIPBOARD_TEXT));
        nav.addItem(navItem("Import",      "import",      VaadinIcon.UPLOAD));
        nav.addItem(navItem("Leaderboard", "leaderboard", VaadinIcon.TROPHY));
        nav.addItem(navItem("Analytics",   "analytics",   VaadinIcon.CHART));
        nav.addItem(navItem("Settings",    "settings",    VaadinIcon.COG));

        Scroller scroller = new Scroller(nav);
        scroller.getStyle()
                .set("flex", "1")
                .set("overflow-y", "auto");

        // ---- Footer inside drawer ----
        Span footerText = new Span("Academic Grade Tracker " + APP_VER);
        footerText.getStyle()
                .set("font-size", "11px")
                .set("color", "rgba(255,255,255,0.35)")
                .set("font-weight", "600")
                .set("letter-spacing", "0.04em")
                .set("text-transform", "uppercase");

        Div footer = new Div(footerText);
        footer.getStyle()
                .set("padding", "16px 20px")
                .set("border-top", "1px solid rgba(255,255,255,0.08)");

        // ---- Assemble drawer ----
        VerticalLayout drawer = new VerticalLayout(brand, scroller, footer);
        drawer.setPadding(false);
        drawer.setSpacing(false);
        drawer.setSizeFull();
        drawer.setFlexGrow(1, scroller);
        drawer.getStyle()
                .set("background",
                        "linear-gradient(180deg, #1e1b4b 0%, #312e81 60%, #1e1b4b 100%)")
                .set("height", "100%");

        addToDrawer(drawer);
    }

    /**
     * Creates a styled SideNavItem and tracks it by route path.
     */
    private SideNavItem navItem(String label, String path, VaadinIcon icon) {
        Icon ic = icon.create();
        ic.setSize("18px");
        ic.getStyle().set("color", "rgba(255,255,255,0.68)");

        SideNavItem item = new SideNavItem(label, path, ic);
        item.getStyle()
                .set("border-radius", "12px")
                .set("margin", "2px 0")
                .set("font-weight", "600")
                .set("font-size", "14px")
                .set("background", "transparent")
                .set("color", "rgba(255,255,255,0.80)");

        navItems.put(path, item);
        return item;
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String currentPath = event.getLocation().getPath();
        if (currentPath == null) {
            currentPath = "";
        }

        for (Map.Entry<String, SideNavItem> entry : navItems.entrySet()) {
            String path = entry.getKey();
            SideNavItem item = entry.getValue();
            boolean active = path.isEmpty()
                    ? currentPath.isEmpty()
                    : currentPath.equals(path) || currentPath.startsWith(path + "/");

            item.getStyle()
                    .set("background", active ? "rgba(165,180,252,0.18)" : "transparent")
                    .set("color", active ? "white" : "rgba(255,255,255,0.80)");

            if (item.getPrefixComponent() != null) {
                item.getPrefixComponent().getElement().getStyle()
                        .set("color", active ? "white" : "rgba(255,255,255,0.68)");
            }
        }
    }

    // ------------------------------------------------------------------
    // Header / top bar
    // ------------------------------------------------------------------

    private void addHeaderContent() {

        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Toggle navigation");
        toggle.getStyle()
                .set("color", "var(--lumo-secondary-text-color)");

        H1 title = new H1(APP_NAME);
        title.getStyle()
                .set("font-size", "var(--lumo-font-size-l)")
                .set("font-weight", "700")
                .set("letter-spacing", "-0.02em")
                .set("margin", "0");

        Button quickAdd = new Button("+ Add student");
        quickAdd.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        quickAdd.addClassName("gt-hide-mobile");
        quickAdd.getStyle()
                .set("border-radius", "999px")
                .set("font-weight", "700");
        quickAdd.addClickListener(e ->
                new StudentFormDialog(studentService, null,
                        () -> UI.getCurrent().getPage().reload()).open());

        themeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        themeButton.setAriaLabel("Toggle dark/light theme");
        themeButton.addClickListener(e -> toggleTheme());

        HorizontalLayout right = new HorizontalLayout(
                buildExportMenu(), quickAdd, buildUserMenu(), themeButton);
        right.setAlignItems(FlexComponent.Alignment.CENTER);
        right.setSpacing(true);
        right.getStyle().set("flex-wrap", "wrap");

        HorizontalLayout header = new HorizontalLayout(toggle, title, right);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(title);
        header.setSpacing(true);
        header.getStyle()
                .set("padding", "0 16px 0 8px")
                .set("height", "56px")
                .set("border-bottom", "1px solid var(--lumo-contrast-10pct)");

        addToNavbar(header);
    }

    // ------------------------------------------------------------------
    // Export menu
    // ------------------------------------------------------------------

    private MenuBar buildExportMenu() {
        MenuBar menu = new MenuBar();
        menu.addThemeVariants(MenuBarVariant.LUMO_SMALL, MenuBarVariant.LUMO_TERTIARY);

        Icon dl = VaadinIcon.DOWNLOAD_ALT.create();
        dl.setSize("16px");
        Span exportLabel = new Span("Export");
        exportLabel.getStyle().set("font-weight", "600");

        HorizontalLayout label = new HorizontalLayout(dl, exportLabel);
        label.setAlignItems(FlexComponent.Alignment.CENTER);
        label.setSpacing(true);
        label.setPadding(false);

        var sub = menu.addItem(label).getSubMenu();

        Icon filterIcon = VaadinIcon.FILTER.create();
        filterIcon.setSize("15px");
        filterIcon.getStyle().set("margin-right", "8px");

        Span customText = new Span("Custom export (filtered)...");
        customText.getStyle().set("font-weight", "700");

        HorizontalLayout customLabel = new HorizontalLayout(filterIcon, customText);
        customLabel.setAlignItems(FlexComponent.Alignment.CENTER);
        customLabel.setSpacing(false);
        customLabel.setPadding(false);

        sub.addItem(customLabel, e -> new ExportDialog(exportService).open());
        sub.add(new Hr());

        sub.addItem(downloadLink(
                "Excel workbook (.xlsx)", VaadinIcon.FILE_TABLE,
                "grade-report-" + ExportService.stamp() + ".xlsx",
                ExportService.XLSX_TYPE, exportService::workbook));
        sub.addItem(downloadLink(
                "Results (.csv)", VaadinIcon.FILE_TEXT_O,
                "results-" + ExportService.stamp() + ".csv",
                ExportService.CSV_TYPE, exportService::resultsCsv));
        sub.addItem(downloadLink(
                "Marks per subject (.csv)", VaadinIcon.FILE_TEXT_O,
                "marks-" + ExportService.stamp() + ".csv",
                ExportService.CSV_TYPE, exportService::marksCsv));
        return menu;
    }

    private Anchor downloadLink(String text, VaadinIcon icon, String fileName,
                                String contentType, Supplier<byte[]> bytes) {
        StreamResource resource = new StreamResource(fileName,
                () -> new ByteArrayInputStream(bytes.get()));
        resource.setContentType(contentType);
        resource.setCacheTime(0);

        Icon ic = icon.create();
        ic.setSize("15px");
        ic.getStyle().set("margin-right", "8px");

        Anchor link = new Anchor(resource, "");
        link.add(ic, new Span(text));
        link.getElement().setAttribute("download", true);
        link.getStyle()
                .set("display", "flex")
                .set("align-items", "center")
                .set("text-decoration", "none")
                .set("color", "inherit")
                .set("font-size", "14px");
        return link;
    }

    // ------------------------------------------------------------------
    // User menu
    // ------------------------------------------------------------------

    private MenuBar buildUserMenu() {
        MenuBar menu = new MenuBar();
        menu.addThemeVariants(MenuBarVariant.LUMO_SMALL, MenuBarVariant.LUMO_TERTIARY);

        String firstName = "Account";
        try {
            AppUser user = currentUserService.getCurrentUser();
            String full = user.getFullName();
            firstName = (full != null && !full.isBlank())
                    ? full.split("\\s+")[0]
                    : user.getEmail();
        } catch (Exception ex) {
            log.warn("Could not load current user for navbar menu: {}", ex.getMessage());
        }

        // Avatar circle with initials
        Span avatar = new Span(firstName.substring(0, 1).toUpperCase());
        avatar.getStyle()
                .set("width", "28px")
                .set("height", "28px")
                .set("border-radius", "50%")
                .set("background", "var(--lumo-primary-color)")
                .set("color", "white")
                .set("font-size", "12px")
                .set("font-weight", "700")
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("flex-shrink", "0");

        Span nameSpan = new Span(firstName);
        nameSpan.getStyle().set("font-weight", "600");

        HorizontalLayout userLabel = new HorizontalLayout(avatar, nameSpan);
        userLabel.setAlignItems(FlexComponent.Alignment.CENTER);
        userLabel.setSpacing(true);
        userLabel.setPadding(false);

        var sub = menu.addItem(userLabel).getSubMenu();
        sub.addItem("Settings", e -> UI.getCurrent().navigate("settings"));
        sub.addItem("Sign out", e -> authenticationContext.logout());

        return menu;
    }

    // ------------------------------------------------------------------
    // Theme
    // ------------------------------------------------------------------

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        getElement().executeJs(
                "const dark = localStorage.getItem($0) === 'dark';"
                        + "if (dark) document.documentElement.setAttribute('theme','dark');"
                        + "return dark;", THEME_KEY)
                .then(Boolean.class, this::updateThemeIcon);
    }

    private void toggleTheme() {
        getElement().executeJs(
                "const root = document.documentElement;"
                        + "const dark = root.getAttribute('theme') !== 'dark';"
                        + "if (dark) root.setAttribute('theme','dark');"
                        + "else root.removeAttribute('theme');"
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
