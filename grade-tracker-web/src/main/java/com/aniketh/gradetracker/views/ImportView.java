package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.service.CsvImportExportService;
import com.aniketh.gradetracker.service.CsvImportExportService.ImportSummary;
import com.aniketh.gradetracker.service.CsvImportExportService.PreviewRow;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import jakarta.annotation.security.PermitAll;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Import page: upload a CSV or Excel file, preview every row with its validation
 * status, then save. Nothing is written to the database until "Save valid rows"
 * is clicked. Supports both the "long" format (student_id, student_name, subject,
 * marks) and a "matrix" format (student_id, name, Maths, Science, ...).
 */
@Route(value = "import", layout = MainLayout.class)
@PageTitle("Import | Student Grade Tracker")
@PermitAll
public class ImportView extends VerticalLayout {

    private final CsvImportExportService importService;

    private final MemoryBuffer buffer = new MemoryBuffer();
    private final Upload upload = new Upload(buffer);

    private final Div summaryBox = new Div();
    private final Grid<PreviewRow> previewGrid = new Grid<>(PreviewRow.class, false);
    private final Button saveButton = new Button("Save valid rows");
    private final Button clearButton = new Button("Clear");

    private List<PreviewRow> currentRows = new ArrayList<>();
    private String currentFileName = "";

    public ImportView(CsvImportExportService importService) {
        this.importService = importService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Import students and marks");
        title.getStyle().set("margin", "0");
        add(title);

        Paragraph hint = new Paragraph(
                "Upload a CSV or Excel (.xlsx) file. Nothing is saved until you review the "
                        + "preview below and click Save. Marks for a subject the student already "
                        + "has will be updated, not duplicated. Maximum file size: 5 MB. Maximum rows: 5,000.");
        hint.getStyle()
                .set("margin", "0 0 var(--lumo-space-s) 0")
                .set("color", "var(--lumo-secondary-text-color)");
        add(hint);

        add(buildUploadBox());
        add(buildSummaryAndActions());
        add(buildPreviewGrid());
        expand(previewGrid);

        resetPreview();
    }

    // ------------------------------------------------------------------
    // Upload box + template download + format help
    // ------------------------------------------------------------------

    private VerticalLayout buildUploadBox() {
        upload.setAcceptedFileTypes(
                ".csv", ".xlsx", "text/csv",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) CsvImportExportService.MAX_BYTES);
        upload.setDropAllowed(true);

        upload.addSucceededListener(event -> {
            if (event.getContentLength() > CsvImportExportService.MAX_BYTES) {
                resetPreview();
                error("File is too large. Maximum size is 5 MB.");
                return;
            }
            try (InputStream in = buffer.getInputStream()) {
                byte[] bytes = readBoundedBytes(in, CsvImportExportService.MAX_BYTES);
                currentFileName = event.getFileName();
                List<PreviewRow> rows = importService.preview(bytes, currentFileName);
                showPreview(rows);
            } catch (IllegalArgumentException ex) {
                resetPreview();
                error(ex.getMessage());
            } catch (IOException ex) {
                resetPreview();
                error("Could not read the uploaded file. Please try again.");
            }
        });

        upload.addFileRejectedListener(event -> error(event.getErrorMessage()));

        Anchor templateLink = buildTemplateLink();

        Span limitsNote = new Span("Max 5 MB · Max 5,000 rows · Supported: .csv and .xlsx");
        limitsNote.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)");

        Html formatHelp = new Html(
                "<div>Two formats work:"
                        + "<br>&bull; <b>Long</b>: columns student_id, student_name, subject, marks"
                        + " (one row per mark)"
                        + "<br>&bull; <b>Matrix</b>: first two columns are student_id and name,"
                        + " every other column header is a subject name</div>");
        formatHelp.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");

        VerticalLayout box = new VerticalLayout(upload, limitsNote, templateLink, formatHelp);
        box.setPadding(true);
        box.setSpacing(true);
        box.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-shadow", "var(--lumo-box-shadow-xs)")
                .set("width", "100%")
                .set("box-sizing", "border-box");
        return box;
    }

    private Anchor buildTemplateLink() {
        StreamResource resource = new StreamResource(
                "import-template.csv",
                () -> new ByteArrayInputStream(importService.sampleCsvTemplate()));
        resource.setContentType("text/csv");

        Icon icon = VaadinIcon.DOWNLOAD.create();
        icon.setSize("14px");
        icon.getStyle().set("margin-right", "var(--lumo-space-xs)");

        Anchor link = new Anchor(resource, "");
        link.add(icon, new Span("Download a sample CSV template"));
        link.getElement().setAttribute("download", true);
        link.getStyle()
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("font-size", "var(--lumo-font-size-s)");
        return link;
    }

    // ------------------------------------------------------------------
    // Summary line + Save / Clear buttons
    // ------------------------------------------------------------------

    private Div buildSummaryAndActions() {
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        saveButton.addClickListener(e -> saveRows());

        clearButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        clearButton.addClickListener(e -> resetPreview());

        HorizontalLayout actions = new HorizontalLayout(saveButton, clearButton);
        actions.setSpacing(true);

        HorizontalLayout row = new HorizontalLayout(summaryBox, actions);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        row.setFlexGrow(1, summaryBox);

        Div box = new Div(row);
        styleBox(box);
        return box;
    }

    private void renderSummary(List<PreviewRow> rows) {
        summaryBox.removeAll();

        if (rows.isEmpty()) {
            Paragraph none = new Paragraph("No file uploaded yet.");
            none.getStyle().set("margin", "0").set("color", "var(--lumo-secondary-text-color)");
            summaryBox.add(none);
            return;
        }

        long valid = rows.stream().filter(PreviewRow::valid).count();
        long invalid = rows.size() - valid;
        long updates = rows.stream().filter(r -> r.valid() && r.isDuplicate()).count();
        long inserts = valid - updates;

        H3 fileLine = new H3(currentFileName + "  (" + rows.size() + " rows)");
        fileLine.getStyle().set("margin", "0 0 var(--lumo-space-xs) 0");

        HorizontalLayout chips = new HorizontalLayout(
                chip("Valid", String.valueOf(valid), "var(--lumo-success-color)"),
                chip("New marks", String.valueOf(inserts), "var(--lumo-primary-color)"),
                chip("Will update", String.valueOf(updates), "var(--lumo-warning-color)"),
                chip("Errors", String.valueOf(invalid), "var(--lumo-error-color)"));
        chips.setSpacing(true);

        summaryBox.add(fileLine, chips);
    }

    private Span chip(String label, String value, String color) {
        Span span = new Span(label + ": " + value);
        span.getStyle()
                .set("background", color)
                .set("color", "white")
                .set("padding", "2px 10px")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("font-size", "var(--lumo-font-size-s)")
                .set("font-weight", "600");
        return span;
    }

    // ------------------------------------------------------------------
    // Preview grid
    // ------------------------------------------------------------------

    private Grid<PreviewRow> buildPreviewGrid() {
        previewGrid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        previewGrid.setMinHeight("300px");
        previewGrid.setSelectionMode(Grid.SelectionMode.NONE);

        previewGrid.addColumn(PreviewRow::rowNumber)
                .setHeader("Row").setAutoWidth(true).setFlexGrow(0);
        previewGrid.addColumn(PreviewRow::studentId)
                .setHeader("Student ID").setAutoWidth(true).setFlexGrow(0);
        previewGrid.addColumn(PreviewRow::studentName)
                .setHeader("Name").setFlexGrow(1);
        previewGrid.addColumn(PreviewRow::subject)
                .setHeader("Subject").setFlexGrow(1);
        previewGrid.addColumn(PreviewRow::rawMarks)
                .setHeader("Marks").setAutoWidth(true).setFlexGrow(0);
        previewGrid.addComponentColumn(this::statusBadge)
                .setHeader("Status").setFlexGrow(1);

        return previewGrid;
    }

    private Span statusBadge(PreviewRow row) {
        Span span;
        if (!row.valid()) {
            span = new Span("Error: " + row.error());
            span.getStyle().set("color", "var(--lumo-error-text-color)");
        } else if (row.isDuplicate()) {
            span = new Span("Will update existing mark");
            span.getStyle().set("color", "var(--lumo-warning-text-color)");
        } else if (row.subject() == null || row.subject().isBlank()) {
            span = new Span("Student only, no mark");
            span.getStyle().set("color", "var(--lumo-secondary-text-color)");
        } else {
            span = new Span("New mark");
            span.getStyle().set("color", "var(--lumo-success-text-color)");
        }
        span.getStyle().set("font-size", "var(--lumo-font-size-s)");
        return span;
    }

    // ------------------------------------------------------------------
    // Preview state
    // ------------------------------------------------------------------

    private void showPreview(List<PreviewRow> rows) {
        currentRows = rows;
        previewGrid.setItems(rows);
        renderSummary(rows);

        boolean hasValid = rows.stream().anyMatch(PreviewRow::valid);
        saveButton.setEnabled(hasValid);
    }

    private void resetPreview() {
        currentRows = new ArrayList<>();
        currentFileName = "";
        previewGrid.setItems(List.of());
        renderSummary(List.of());
        saveButton.setEnabled(false);
        upload.clearFileList();
    }

    // ------------------------------------------------------------------
    // Save
    // ------------------------------------------------------------------

    private void saveRows() {
        if (currentRows.isEmpty()) {
            error("Upload a file first.");
            return;
        }
        try {
            ImportSummary summary = importService.save(currentRows);
            success(String.format(
                    Locale.ROOT,
                    "%d rows saved, %d students created, %d subjects added to your list.",
                    summary.rowsProcessed(),
                    summary.studentsCreated(),
                    summary.subjectsAdded()));
            resetPreview();
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
        } catch (RuntimeException ex) {
            error("Could not save the import. Please try again.");
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static byte[] readBoundedBytes(InputStream in, long maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        long total = 0;
        int read;
        while ((read = in.read(chunk)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new IllegalArgumentException("File is too large. Maximum size is 5 MB.");
            }
            out.write(chunk, 0, read);
        }
        return out.toByteArray();
    }

    private static void styleBox(Div box) {
        box.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-shadow", "var(--lumo-box-shadow-xs)")
                .set("padding", "var(--lumo-space-m)")
                .set("width", "100%")
                .set("box-sizing", "border-box");
    }

    private static void success(String text) {
        Notification n = Notification.show(text, 4000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private static void error(String text) {
        Notification n = Notification.show(
                text == null ? "Something went wrong." : text,
                5000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
