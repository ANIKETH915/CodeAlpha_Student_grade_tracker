package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.service.StudentService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;

/**
 * Popup to add a new student or edit an existing one.
 *
 * Add:  new StudentFormDialog(studentService, null, this::refresh).open();
 * Edit: new StudentFormDialog(studentService, student, this::refresh).open();
 *
 * This is not a Spring bean. The view creates it with "new" and passes the service in.
 * In edit mode the ID is read-only, because the ID can never change.
 */
public class StudentFormDialog extends Dialog {

    private final StudentService studentService;
    private final Runnable onSaved;
    private final boolean editMode;

    private final TextField idField = new TextField("Student ID");
    private final TextField nameField = new TextField("Student name");

    public StudentFormDialog(StudentService studentService, Student student, Runnable onSaved) {
        this.studentService = studentService;
        this.onSaved = onSaved;
        this.editMode = student != null;

        setHeaderTitle(editMode ? "Edit student" : "Add student");
        setWidth("420px");
        setCloseOnOutsideClick(false);

        configureFields();
        if (editMode) {
            idField.setValue(student.getStudentId());
            idField.setReadOnly(true);
            nameField.setValue(student.getStudentName());
        }

        VerticalLayout form = new VerticalLayout(idField, nameField);
        form.setPadding(false);
        form.setSpacing(true);
        add(form);

        Button cancel = new Button("Cancel", e -> close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button save = new Button(editMode ? "Save changes" : "Add student", e -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickShortcut(Key.ENTER);

        getFooter().add(cancel, save);

        // Put the cursor in the first field you can type in
        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                (editMode ? nameField : idField).focus();
            }
        });
    }

    private void configureFields() {
        idField.setWidthFull();
        idField.setMaxLength(20);
        idField.setAllowedCharPattern("[A-Za-z0-9_-]");
        idField.setPlaceholder("For example CS101");
        idField.setHelperText("Letters, numbers, - or _ (max 20)");
        idField.addValueChangeListener(e -> idField.setInvalid(false));

        nameField.setWidthFull();
        nameField.setMaxLength(100);
        nameField.setAllowedCharPattern("[A-Za-z ]");
        nameField.setPlaceholder("For example Ravi Kumar");
        nameField.setHelperText("Letters and spaces only (2 to 100)");
        nameField.addValueChangeListener(e -> nameField.setInvalid(false));
    }

    private void save() {
        idField.setInvalid(false);
        nameField.setInvalid(false);
        try {
            if (editMode) {
                studentService.updateName(idField.getValue(), nameField.getValue());
                showSuccess("Student updated.");
            } else {
                studentService.create(idField.getValue(), nameField.getValue());
                showSuccess("Student added.");
            }
            close();
            onSaved.run();
        } catch (IllegalArgumentException ex) {
            showFieldError(ex.getMessage());
        } catch (RuntimeException ex) {
            Notification error = Notification.show(
                    "Could not save the student. Please try again.", 4000, Notification.Position.MIDDLE);
            error.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    // Show the message under the field it belongs to
    private void showFieldError(String message) {
        String text = message == null ? "Invalid input." : message;
        String lower = text.toLowerCase();

        if (lower.contains("not found")) {
            // Student was deleted by someone else while this popup was open
            Notification error = Notification.show(text, 4000, Notification.Position.MIDDLE);
            error.addThemeVariants(NotificationVariant.LUMO_ERROR);
            close();
            onSaved.run();
        } else if (text.startsWith("Student ID")) {
            idField.setErrorMessage(text);
            idField.setInvalid(true);
            idField.focus();
        } else {
            nameField.setErrorMessage(text);
            nameField.setInvalid(true);
            nameField.focus();
        }
    }

    private static void showSuccess(String text) {
        Notification ok = Notification.show(text, 3000, Notification.Position.BOTTOM_START);
        ok.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}
