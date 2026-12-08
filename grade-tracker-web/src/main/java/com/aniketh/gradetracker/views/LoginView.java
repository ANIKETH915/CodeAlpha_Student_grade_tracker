package com.aniketh.gradetracker.views;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Public login page.
 *
 * Spring Security processes the form submit at /login. On failure it redirects
 * back to /login?error. On logout it can redirect to /login?signedout.
 */
@Route("login")
@PageTitle("Sign In | Student Grade Tracker")
@AnonymousAllowed
public class LoginView extends HorizontalLayout implements BeforeEnterObserver {

    private final LoginForm loginForm = new LoginForm();

    public LoginView() {
        setSizeFull();
        setPadding(false);
        setSpacing(false);
        setAlignItems(FlexComponent.Alignment.STRETCH);
        getStyle()
                .set("min-height", "100vh")
                .set("background", "var(--lumo-base-color)");

        Div brandPanel = buildBrandPanel();
        brandPanel.addClassName("gt-auth-brand");
        Div formPanel = buildFormPanel();
        formPanel.addClassName("gt-auth-form");

        add(brandPanel, formPanel);
        setFlexGrow(1.12, brandPanel);
        setFlexGrow(0.88, formPanel);
    }

    private Div buildBrandPanel() {
        Div badge = new Div();
        badge.setText("Academic Performance Workspace");
        badge.getStyle()
                .set("display", "inline-flex")
                .set("width", "fit-content")
                .set("padding", "7px 14px")
                .set("border-radius", "999px")
                .set("background", "rgba(255,255,255,0.14)")
                .set("border", "1px solid rgba(255,255,255,0.24)")
                .set("color", "white")
                .set("font-weight", "700")
                .set("font-size", "13px")
                .set("letter-spacing", "0.02em");

        H1 title = new H1("Track grades.\nImport sheets.\nOwn your data.");
        title.getStyle()
                .set("font-size", "clamp(34px, 4.6vw, 58px)")
                .set("line-height", "1.06")
                .set("margin", "24px 0 16px 0")
                .set("letter-spacing", "-0.055em")
                .set("font-weight", "900")
                .set("white-space", "pre-line")
                .set("color", "white");

        Paragraph subtitle = new Paragraph(
                "A private grade-management dashboard for students, marks, Excel imports, reports and class analytics.");
        subtitle.getStyle()
                .set("font-size", "17px")
                .set("max-width", "500px")
                .set("line-height", "1.65")
                .set("margin", "0 0 34px 0")
                .set("color", "rgba(255,255,255,0.78)");

        Div metricCards = buildMetricCards();
        Div featureList = buildFeatureList();

        VerticalLayout content = new VerticalLayout(
                badge,
                title,
                subtitle,
                metricCards,
                featureList
        );
        content.setPadding(false);
        content.setSpacing(false);
        content.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        content.getStyle()
                .set("height", "100%")
                .set("max-width", "660px")
                .set("margin", "0 auto")
                .set("position", "relative")
                .set("z-index", "1");

        Div topBlob = new Div();
        topBlob.getStyle()
                .set("position", "absolute")
                .set("width", "520px")
                .set("height", "520px")
                .set("top", "-180px")
                .set("left", "-180px")
                .set("background", "rgba(99,102,241,0.38)")
                .set("border-radius", "50%")
                .set("filter", "blur(80px)")
                .set("pointer-events", "none");

        Div bottomBlob = new Div();
        bottomBlob.getStyle()
                .set("position", "absolute")
                .set("width", "420px")
                .set("height", "420px")
                .set("right", "-160px")
                .set("bottom", "-160px")
                .set("background", "rgba(14,165,233,0.28)")
                .set("border-radius", "50%")
                .set("filter", "blur(80px)")
                .set("pointer-events", "none");

        Div panel = new Div(topBlob, bottomBlob, content);
        panel.getStyle()
                .set("box-sizing", "border-box")
                .set("min-height", "100vh")
                .set("padding", "clamp(34px, 6vw, 72px)")
                .set("background",
                        "linear-gradient(135deg, #111827 0%, #312e81 42%, #0f766e 100%)")
                .set("position", "relative")
                .set("overflow", "hidden");
        return panel;
    }

    private Div buildMetricCards() {
        Div row = new Div(
                metricCard("Pass Rate", "87%", VaadinIcon.CHECK_CIRCLE, "#22c55e"),
                metricCard("Class Avg", "74.3", VaadinIcon.CHART_LINE, "#38bdf8"),
                metricCard("Top Score", "98", VaadinIcon.TROPHY, "#f59e0b")
        );
        row.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(3, minmax(0, 1fr))")
                .set("gap", "14px")
                .set("margin", "0 0 30px 0")
                .set("max-width", "520px");
        return row;
    }

    private Div metricCard(String label, String value, VaadinIcon icon, String color) {
        Icon iconComponent = icon.create();
        iconComponent.setSize("19px");
        iconComponent.getStyle()
                .set("color", color)
                .set("margin-bottom", "12px");

        Span valueSpan = new Span(value);
        valueSpan.getStyle()
                .set("display", "block")
                .set("font-size", "28px")
                .set("line-height", "1")
                .set("font-weight", "900")
                .set("letter-spacing", "-0.04em")
                .set("color", "white");

        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("display", "block")
                .set("margin-top", "6px")
                .set("font-size", "12px")
                .set("font-weight", "700")
                .set("color", "rgba(255,255,255,0.62)")
                .set("text-transform", "uppercase")
                .set("letter-spacing", "0.06em");

        Div card = new Div(iconComponent, valueSpan, labelSpan);
        card.getStyle()
                .set("padding", "18px")
                .set("border-radius", "18px")
                .set("background", "rgba(255,255,255,0.105)")
                .set("border", "1px solid rgba(255,255,255,0.18)")
                .set("box-shadow", "0 18px 50px rgba(0,0,0,0.12)")
                .set("backdrop-filter", "blur(12px)");
        return card;
    }

    private Div buildFeatureList() {
        Div list = new Div(
                featureRow(VaadinIcon.LOCK, "Private records per login account"),
                featureRow(VaadinIcon.UPLOAD, "Bulk Excel / CSV import with preview"),
                featureRow(VaadinIcon.DOWNLOAD_ALT, "One-click CSV and Excel export"),
                featureRow(VaadinIcon.CHART, "Dashboard, leaderboard and subject analytics")
        );
        list.getStyle()
                .set("display", "grid")
                .set("gap", "12px")
                .set("max-width", "500px");
        return list;
    }

    private Div featureRow(VaadinIcon icon, String text) {
        Icon iconComponent = icon.create();
        iconComponent.setSize("17px");
        iconComponent.getStyle()
                .set("color", "rgba(255,255,255,0.85)")
                .set("flex-shrink", "0");

        Span label = new Span(text);
        label.getStyle()
                .set("font-size", "14px")
                .set("font-weight", "600")
                .set("color", "rgba(255,255,255,0.82)");

        Div row = new Div(iconComponent, label);
        row.getStyle()
                .set("display", "flex")
                .set("align-items", "center")
                .set("gap", "11px");
        return row;
    }

    private Div buildFormPanel() {
        H2 title = new H2("Welcome back");
        title.getStyle()
                .set("margin", "0")
                .set("font-size", "30px")
                .set("font-weight", "900")
                .set("letter-spacing", "-0.04em");

        Paragraph hint = new Paragraph("Sign in to continue to your private grade workspace.");
        hint.getStyle()
                .set("margin", "8px 0 24px 0")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "15px")
                .set("line-height", "1.55");

        loginForm.setAction("login");
        loginForm.setForgotPasswordButtonVisible(false);
        loginForm.getElement().setAttribute("no-autofocus", true);
        loginForm.getStyle().set("width", "100%");

        Div divider = divider("New here?");

        Anchor register = new Anchor("/register", "Create your account");
        register.getStyle()
                .set("display", "block")
                .set("width", "100%")
                .set("box-sizing", "border-box")
                .set("text-align", "center")
                .set("padding", "12px 14px")
                .set("border-radius", "12px")
                .set("border", "1px solid var(--lumo-primary-color)")
                .set("font-weight", "800")
                .set("text-decoration", "none")
                .set("color", "var(--lumo-primary-text-color)");

        VerticalLayout card = new VerticalLayout(title, hint, loginForm, divider, register);
        card.setPadding(false);
        card.setSpacing(false);
        card.setWidth("min(420px, 100%)");
        card.getStyle()
                .set("padding", "38px")
                .set("box-sizing", "border-box")
                .set("border-radius", "28px")
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 26px 90px rgba(15, 23, 42, 0.18), 0 6px 22px rgba(15, 23, 42, 0.08)");

        VerticalLayout wrapper = new VerticalLayout(card);
        wrapper.setSizeFull();
        wrapper.setPadding(false);
        wrapper.setAlignItems(FlexComponent.Alignment.CENTER);
        wrapper.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        wrapper.getStyle()
                .set("min-height", "100vh")
                .set("padding", "32px 20px")
                .set("box-sizing", "border-box")
                .set("background",
                        "radial-gradient(circle at top right, var(--lumo-primary-color-10pct), transparent 34%), "
                                + "linear-gradient(180deg, var(--lumo-contrast-5pct), var(--lumo-base-color))");

        Div panel = new Div(wrapper);
        panel.getStyle()
                .set("box-sizing", "border-box")
                .set("min-height", "100vh");
        return panel;
    }

    private Div divider(String text) {
        Div left = new Div();
        left.getStyle()
                .set("height", "1px")
                .set("flex", "1")
                .set("background", "var(--lumo-contrast-10pct)");

        Span label = new Span(text);
        label.getStyle()
                .set("padding", "0 12px")
                .set("font-size", "13px")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("white-space", "nowrap");

        Div right = new Div();
        right.getStyle()
                .set("height", "1px")
                .set("flex", "1")
                .set("background", "var(--lumo-contrast-10pct)");

        Div row = new Div(left, label, right);
        row.getStyle()
                .set("display", "flex")
                .set("align-items", "center")
                .set("width", "100%")
                .set("margin", "24px 0 16px 0");
        return row;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            loginForm.setError(true);
        }

        if (event.getLocation().getQueryParameters().getParameters().containsKey("signedout")) {
            Notification notification = Notification.show(
                    "You have been signed out securely.",
                    4000,
                    Notification.Position.TOP_CENTER);
            notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        }

        if (event.getLocation().getQueryParameters().getParameters().containsKey("registered")) {
            Notification notification = Notification.show(
                    "Account created. Please sign in.",
                    4000,
                    Notification.Position.TOP_CENTER);
            notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        }
    }
}
