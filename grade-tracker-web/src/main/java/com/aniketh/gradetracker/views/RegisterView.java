package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.service.AppUserService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Public registration page. Creates an account (BCrypt-hashed password)
 * and sends the user to the login page.
 */
@Route("register")
@PageTitle("Register | Student Grade Tracker")
@AnonymousAllowed
public class RegisterView extends VerticalLayout {

    private final AppUserService appUserService;

    private final TextField fullName = new TextField("Full name");
    private final EmailField email = new EmailField("Email");
    private final PasswordField password = new PasswordField("Password");
    private final PasswordField confirmPassword = new PasswordField("Confirm password");
    private final Button createButton = new Button("Create account");

    public RegisterView(AppUserService appUserService) {
        this.appUserService = appUserService;

        setSizeFull();
        setPadding(false);
        addClassName("gt-auth-form");
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        getStyle()
                .set("min-height", "100vh")
                .set("box-sizing", "border-box")
                .set("background",
                        "radial-gradient(circle at top left, rgba(255,255,255,0.22), transparent 32%),"
                                + "linear-gradient(135deg, #312e81 0%, #4f46e5 48%, #06b6d4 100%)");

        add(buildCard());
    }

    private VerticalLayout buildCard() {
        H2 title = new H2("Create your account");
        title.getStyle()
                .set("margin", "0")
                .set("font-size", "30px")
                .set("letter-spacing", "-0.03em");

        Paragraph hint = new Paragraph(
                "Your students, marks and subjects stay private to your account.");
        hint.getStyle()
                .set("margin", "0 0 var(--lumo-space-m) 0")
                .set("color", "var(--lumo-secondary-text-color)");

        fullName.setWidthFull();
        fullName.setMaxLength(100);
        fullName.setAutofocus(true);

        email.setWidthFull();
        email.setMaxLength(160);
        email.setErrorMessage("Enter a valid email address");

        password.setWidthFull();
        password.setMaxLength(72);
        password.setRevealButtonVisible(true);
        password.setHelperText("At least 8 characters, with a letter and a number");

        confirmPassword.setWidthFull();
        confirmPassword.setMaxLength(72);
        confirmPassword.setRevealButtonVisible(true);

        createButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        createButton.setWidthFull();
        createButton.addClickShortcut(Key.ENTER);
        createButton.addClickListener(e -> register());

        Anchor loginLink = new Anchor("/login", "Sign in");
        loginLink.getStyle()
                .set("font-weight", "700")
                .set("text-decoration", "none");

        Paragraph loginText = new Paragraph("Already have an account? ");
        loginText.getStyle()
                .set("margin", "var(--lumo-space-m) 0 0 0")
                .set("color", "var(--lumo-secondary-text-color)");
        loginText.add(loginLink);

        VerticalLayout card = new VerticalLayout(
                title, hint, fullName, email, password, confirmPassword, createButton, loginText);
        card.setPadding(false);
        card.setSpacing(true);
        card.setWidth("min(420px, 100%)");
        card.getStyle()
                .set("padding", "34px")
                .set("box-sizing", "border-box")
                .set("border-radius", "26px")
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("box-shadow", "0 24px 80px rgba(15, 23, 42, 0.28)");
        return card;
    }

    private void register() {
        createButton.setEnabled(false);
        try {
            appUserService.register(
                    fullName.getValue(),
                    email.getValue(),
                    password.getValue(),
                    confirmPassword.getValue());

            password.clear();
            confirmPassword.clear();
            UI.getCurrent().navigate("login?registered");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        } catch (RuntimeException ex) {
            showError("Could not create the account. Please try again.");
        } finally {
            createButton.setEnabled(true);
        }
    }

    private static void showError(String text) {
        Notification n = Notification.show(
                text == null ? "Something went wrong." : text,
                5000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
