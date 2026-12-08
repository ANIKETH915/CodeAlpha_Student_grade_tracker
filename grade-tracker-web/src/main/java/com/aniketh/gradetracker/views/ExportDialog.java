package com.aniketh.gradetracker.views;

import com.aniketh.gradetracker.service.ExportFilter;
import com.aniketh.gradetracker.service.ExportService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.radiobutton.RadioGroupVariant;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.StreamResource;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Custom export dialog with live filter preview.
 *
 * Lets the user pick status (all / passed / failed / no marks), grade,
 * percentage range, a subject + marks condition, a name/ID search, and
 * the export format. A live counter shows how many students match before
 * the file is downloaded.
 */
public class ExportDialog extends Dialog {

    private static final String FMT_EXCEL   = "Excel workbook (.xlsx)";
    private static final String FMT_RESULTS = "Results (.csv)";
    private static final String FMT_MARKS   = "Marks per subject (.csv)";

    private final ExportService exportService;
    private final int totalStudents;

    private final RadioButtonGroup<String> statusGroup = new RadioButtonGroup<>();
    private final MultiSelectComboBox<String> gradeBox = new MultiSelectComboBox<>("Grades");
    private final NumberField percentMin = new NumberField("Min %");
    private final NumberField percentMax = new NumberField("Max %");
    private final TextField searchField = new TextField("Name / ID search");
    private final ComboBox<String> subjectBox = new ComboBox<>("Subject");
    private final Select<String> markCondition = new Select<>();
    private final NumberField markValue = new NumberField("Mark");
    private final NumberField markMin = new NumberField("Min mark");
    private final NumberField markMax = new NumberField("Max mark");

    private final RadioButtonGroup<String> formatGroup = new RadioButtonGroup<>();

    private final Span countBadge = new Span();
    private final Span markSubjectHint = new Span(
            "Pick a subject, otherwise this mark condition is ignored.");
    private final Button downloadButton = new Button(
            "Download", VaadinIcon.DOWNLOAD_ALT.create());
    private final Anchor downloadAnchor = new Anchor();
    private int lastMatching;

    public ExportDialog(ExportService exportService) {
        this.exportService = exportService;
        this.totalStudents = exportService.countMatching(ExportFilter.all());

        setHeaderTitle("Custom Export");
        setWidth("640px");
        setMaxWidth("95vw");
        setDraggable(true);
        setResizable(false);

        add(buildBody());
        getFooter().add(buildFooter());

        applyMatchCount(this.totalStudents, buildFilter());
    }

    // ------------------------------------------------------------------
    // Body
    // ------------------------------------------------------------------

    private VerticalLayout buildBody() {
        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        body.add(sectionLabel("Who to export"));
        body.add(buildStatusRow());

        body.add(sectionLabel("Grade filter (optional)"));
        body.add(buildGradeAndPercentageRow());

        body.add(sectionLabel("Subject marks filter (optional)"));
        body.add(buildSubjectMarksRow());

        body.add(sectionLabel("Search (optional)"));
        searchField.setPlaceholder("e.g. CS101 or Aarav");
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.addValueChangeListener(e -> updateCount());
        body.add(searchField);

        body.add(sectionLabel("Export format"));
        body.add(buildFormatRow());

        return body;
    }

    private Div sectionLabel(String text) {
        Span label = new Span(text);
        label.getStyle()
                .set("font-weight", "700")
                .set("font-size", "var(--lumo-font-size-s)")
                .set("text-transform", "uppercase")
                .set("letter-spacing", "0.06em")
                .set("color", "var(--lumo-secondary-text-color)");

        Div line = new Div();
        line.getStyle()
                .set("flex", "1")
                .set("height", "1px")
                .set("background", "var(--lumo-contrast-10pct)")
                .set("align-self", "center");

        Div row = new Div(label, line);
        row.getStyle()
                .set("display", "flex")
                .set("gap", "10px")
                .set("align-items", "center")
                .set("margin-top", "var(--lumo-space-m)");
        return row;
    }

    // ------------------------------------------------------------------
    // Status row
    // ------------------------------------------------------------------

    private HorizontalLayout buildStatusRow() {
        statusGroup.setItems("All students", "Passed only", "Failed only", "No marks yet");
        statusGroup.setValue("All students");
        statusGroup.addThemeVariants(RadioGroupVariant.LUMO_HELPER_ABOVE_FIELD);
        statusGroup.addValueChangeListener(e -> updateCount());

        HorizontalLayout row = new HorizontalLayout(statusGroup);
        row.setSpacing(true);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    // ------------------------------------------------------------------
    // Grade and percentage row
    // ------------------------------------------------------------------

    private FlexLayout buildGradeAndPercentageRow() {
        gradeBox.setItems(com.aniketh.gradetracker.service.GradeService.GRADE_ORDER);
        gradeBox.setPlaceholder("Any grade");
        gradeBox.setWidth("240px");
        gradeBox.addValueChangeListener(e -> updateCount());

        percentMin.setMin(0);
        percentMin.setMax(100);
        percentMin.setStep(1);
        percentMin.setPlaceholder("0");
        percentMin.setWidth("110px");
        percentMin.addValueChangeListener(e -> updateCount());

        percentMax.setMin(0);
        percentMax.setMax(100);
        percentMax.setStep(1);
        percentMax.setPlaceholder("100");
        percentMax.setWidth("110px");
        percentMax.addValueChangeListener(e -> updateCount());

        Span to = new Span("to");
        to.getStyle().set("align-self", "flex-end").set("padding-bottom", "8px");

        FlexLayout row = new FlexLayout(gradeBox, percentMin, to, percentMax);
        row.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        row.getStyle().set("gap", "var(--lumo-space-m)").set("align-items", "end");
        return row;
    }

    // ------------------------------------------------------------------
    // Subject + marks row
    // ------------------------------------------------------------------

    private VerticalLayout buildSubjectMarksRow() {
        List<String> subjects = exportService.subjectNames();
        subjectBox.setItems(subjects);
        subjectBox.setPlaceholder("Any subject");
        subjectBox.setClearButtonVisible(true);
        subjectBox.setWidth("200px");
        subjectBox.addValueChangeListener(e -> {
            updateMarkFieldVisibility();
            updateCount();
        });

        markCondition.setLabel("Condition");
        markCondition.setItems(
                ExportFilter.MARK_ANY,
                ExportFilter.MARK_GTE,
                ExportFilter.MARK_LTE,
                ExportFilter.MARK_EQ,
                ExportFilter.MARK_BETWEEN);
        markCondition.setValue(ExportFilter.MARK_ANY);
        markCondition.setWidth("140px");
        markCondition.addValueChangeListener(e -> {
            updateMarkFieldVisibility();
            updateCount();
        });

        markValue.setMin(0);
        markValue.setMax(100);
        markValue.setStep(1);
        markValue.setWidth("110px");
        markValue.addValueChangeListener(e -> updateCount());

        markMin.setMin(0);
        markMin.setMax(100);
        markMin.setStep(1);
        markMin.setWidth("110px");
        markMin.addValueChangeListener(e -> updateCount());

        markMax.setMin(0);
        markMax.setMax(100);
        markMax.setStep(1);
        markMax.setWidth("110px");
        markMax.addValueChangeListener(e -> updateCount());

        FlexLayout row = new FlexLayout(
                subjectBox, markCondition, markValue, markMin, markMax);
        row.setFlexWrap(FlexLayout.FlexWrap.WRAP);
        row.getStyle().set("gap", "var(--lumo-space-m)").set("align-items", "end");

        markSubjectHint.getStyle()
                .set("color", "var(--lumo-error-text-color)")
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("margin-top", "4px");

        VerticalLayout wrapper = new VerticalLayout(row, markSubjectHint);
        wrapper.setPadding(false);
        wrapper.setSpacing(false);

        updateMarkFieldVisibility();
        return wrapper;
    }

    private void updateMarkFieldVisibility() {
        String condition = markCondition.getValue();
        boolean oneValue = ExportFilter.MARK_GTE.equals(condition)
                || ExportFilter.MARK_LTE.equals(condition)
                || ExportFilter.MARK_EQ.equals(condition);
        boolean between = ExportFilter.MARK_BETWEEN.equals(condition);

        markValue.setVisible(oneValue);
        markMin.setVisible(between);
        markMax.setVisible(between);

        boolean hasSubject = subjectBox.getValue() != null && !subjectBox.getValue().isBlank();
        boolean hasCondition = condition != null && !ExportFilter.MARK_ANY.equals(condition);
        markSubjectHint.setVisible(hasCondition && !hasSubject);
    }

    // ------------------------------------------------------------------
    // Format row
    // ------------------------------------------------------------------

    private HorizontalLayout buildFormatRow() {
        formatGroup.setItems(FMT_EXCEL, FMT_RESULTS, FMT_MARKS);
        formatGroup.setValue(FMT_EXCEL);
        formatGroup.addValueChangeListener(e -> updateDownloadTarget(lastMatching, buildFilter()));

        HorizontalLayout row = new HorizontalLayout(formatGroup);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    // ------------------------------------------------------------------
    // Footer: live count + download
    // ------------------------------------------------------------------

    private HorizontalLayout buildFooter() {
        countBadge.getStyle()
                .set("background", "var(--lumo-primary-color-10pct)")
                .set("color", "var(--lumo-primary-text-color)")
                .set("padding", "6px 14px")
                .set("border-radius", "999px")
                .set("font-weight", "700")
                .set("font-size", "var(--lumo-font-size-s)");

        downloadButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        downloadAnchor.getElement().setAttribute("download", true);
        downloadAnchor.getStyle().set("text-decoration", "none");
        downloadAnchor.add(downloadButton);

        Button closeButton = new Button("Close", e -> close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        HorizontalLayout footer = new HorizontalLayout(
                countBadge, closeButton, downloadAnchor);
        footer.setWidthFull();
        footer.setAlignItems(FlexComponent.Alignment.CENTER);
        footer.expand(countBadge);
        footer.setSpacing(true);
        return footer;
    }

    // ------------------------------------------------------------------
    // Live count & stream resource target
    // ------------------------------------------------------------------

    private void updateCount() {
        ExportFilter filter = buildFilter();
        int matching = exportService.countMatching(filter);
        applyMatchCount(matching, filter);
    }

    private void applyMatchCount(int matching, ExportFilter filter) {
        this.lastMatching = matching;
        countBadge.setText(matching + " of " + totalStudents + " students will be exported");
        updateDownloadTarget(matching, filter);
    }

    private void updateDownloadTarget(int matching, ExportFilter filter) {
        String format = formatGroup.getValue();
        downloadButton.setText("Download " + format);
        downloadButton.setIcon(VaadinIcon.DOWNLOAD_ALT.create());

        if (matching <= 0) {
            downloadButton.setEnabled(false);
            downloadAnchor.getElement().removeAttribute("href");
            return;
        }

        downloadButton.setEnabled(true);

        String stamp = LocalDate.now().toString();
        String label = exportService.fileLabel(filter);

        String fileName;
        String contentType;
        if (FMT_EXCEL.equals(format)) {
            fileName = "grade-report-" + label + "-" + stamp + ".xlsx";
            contentType = ExportService.XLSX_TYPE;
        } else if (FMT_RESULTS.equals(format)) {
            fileName = "results-" + label + "-" + stamp + ".csv";
            contentType = ExportService.CSV_TYPE;
        } else {
            fileName = "marks-" + label + "-" + stamp + ".csv";
            contentType = ExportService.CSV_TYPE;
        }

        final ExportFilter filterSnapshot = filter;
        final String formatSnapshot = format;
        StreamResource resource = new StreamResource(
                fileName,
                () -> new ByteArrayInputStream(exportBytes(filterSnapshot, formatSnapshot)));
        resource.setContentType(contentType);
        resource.setCacheTime(0);
        downloadAnchor.setHref(resource);
    }

    private byte[] exportBytes(ExportFilter filter, String format) {
        if (FMT_EXCEL.equals(format)) {
            return exportService.workbook(filter);
        }
        if (FMT_RESULTS.equals(format)) {
            return exportService.resultsCsv(filter);
        }
        return exportService.marksCsv(filter);
    }

    // ------------------------------------------------------------------
    // Filter builder
    // ------------------------------------------------------------------

    private ExportFilter buildFilter() {
        String status = switch (statusGroup.getValue()) {
            case "Passed only" -> ExportFilter.PASS;
            case "Failed only" -> ExportFilter.FAIL;
            case "No marks yet" -> ExportFilter.NO_MARKS;
            default -> ExportFilter.ANY;
        };

        Set<String> grades = gradeBox.getValue();

        return new ExportFilter(
                searchField.getValue(),
                status,
                grades,
                percentMin.getValue(),
                percentMax.getValue(),
                subjectBox.getValue(),
                markCondition.getValue(),
                markValue.getValue(),
                markMin.getValue(),
                markMax.getValue()
        );
    }
}
