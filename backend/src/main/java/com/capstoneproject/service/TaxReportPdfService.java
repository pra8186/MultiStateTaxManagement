package com.capstoneproject.service;

import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.dto.TaxReportStateSummary;
import com.capstoneproject.dto.TaxReportWorkDayEntryDetail;
import com.capstoneproject.dto.TaxReportYearSummary;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

@Service
public class TaxReportPdfService {

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font SECTION_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
    private static final Font BODY_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.US);

    public byte[] generatePdf(TaxReportResult report) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
            PdfWriter.getInstance(document, output);
            document.open();

            document.add(new Paragraph("Tax Report", TITLE_FONT));
            document.add(new Paragraph(
                    "Date range: " + report.startDate() + " to " + report.endDate(),
                    BODY_FONT));
            document.add(spacer());

            document.add(new Paragraph("Summary", SECTION_FONT));
            document.add(new Paragraph(
                    "Total income: " + formatCurrency(report.totalIncome()), BODY_FONT));
            document.add(new Paragraph(
                    "Total tax deducted: " + formatCurrency(report.totalTaxDeducted()), BODY_FONT));
            document.add(new Paragraph(
                    "Net income after tax: " + formatCurrency(report.netIncomeAfterTax()), BODY_FONT));
            document.add(spacer());

            document.add(new Paragraph("Work day entries", SECTION_FONT));
            document.add(buildEntriesTable(report));
            document.add(spacer());

            if (!report.yearSummaries().isEmpty()) {
                document.add(new Paragraph("Year-wise deduction summary", SECTION_FONT));
                for (TaxReportYearSummary summary : report.yearSummaries()) {
                    addYearSummarySection(document, summary);
                    document.add(spacer());
                }
            }

            document.close();
            return output.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to generate tax report PDF", ex);
        } finally {
            try {
                output.close();
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to close PDF output stream", ex);
            }
        }
    }

    public String buildFileName(TaxReportResult report) {
        return "Report_" + report.startDate() + "_" + report.endDate() + ".pdf";
    }

    private PdfPTable buildEntriesTable(TaxReportResult report) throws DocumentException {
        float[] widths = {10f, 10f, 7f, 10f, 14f, 14f, 10f, 8f};
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100f);
        table.setSpacingBefore(8f);

        addHeaderRow(table,
                "Start", "End", "Days", "Income", "Working state", "Home state", "Work type", "Tax year");

        for (TaxReportWorkDayEntryDetail entry : report.workDayEntries()) {
            table.addCell(bodyCell(entry.startDate().toString()));
            table.addCell(bodyCell(entry.endDate().toString()));
            table.addCell(bodyCell(String.valueOf(entry.daysWorked())));
            table.addCell(bodyCell(formatCurrency(entry.income())));
            table.addCell(bodyCell(entry.workingStateName() + " (" + entry.workingStateCode() + ")"));
            table.addCell(bodyCell(entry.homeStateName() + " (" + entry.homeStateCode() + ")"));
            table.addCell(bodyCell(formatWorkType(entry.workType())));
            table.addCell(bodyCell(String.valueOf(entry.taxYear())));
        }

        return table;
    }

    private void addYearSummarySection(Document document, TaxReportYearSummary summary)
            throws DocumentException {
        document.add(new Paragraph("Tax year " + summary.taxYear(), SECTION_FONT));
        document.add(new Paragraph("Income: " + formatCurrency(summary.totalIncome()), BODY_FONT));
        document.add(new Paragraph(
                "Tax deducted: " + formatCurrency(summary.totalTaxDeducted()), BODY_FONT));
        document.add(new Paragraph(
                "Net after tax: " + formatCurrency(summary.netIncomeAfterTax()), BODY_FONT));

        if (summary.federalTax() != null && summary.federalTax().compareTo(BigDecimal.ZERO) > 0) {
            document.add(new Paragraph(
                    "Federal tax: " + formatCurrency(summary.federalTax()), BODY_FONT));
        }

        if (summary.states() != null && !summary.states().isEmpty()) {
            document.add(buildStateTable(summary));
        }
    }

    private PdfPTable buildStateTable(TaxReportYearSummary summary) throws DocumentException {
        float[] widths = {18f, 14f, 18f, 18f, 18f};
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100f);
        table.setSpacingBefore(6f);

        addHeaderRow(table, "State", "State tax", "Standard deduction", "Dependent exemption", "Reciprocity credit");

        for (TaxReportStateSummary state : summary.states()) {
            table.addCell(bodyCell(state.stateName()));
            table.addCell(bodyCell(formatOptionalCurrency(state.stateTaxDeducted())));
            table.addCell(bodyCell(formatOptionalCurrency(state.standardDeduction())));
            table.addCell(bodyCell(formatOptionalCurrency(state.dependentExemption())));
            table.addCell(bodyCell(formatOptionalCurrency(state.reciprocityCredit())));
        }

        return table;
    }

    private void addHeaderRow(PdfPTable table, String... headers) {
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, HEADER_FONT));
            cell.setHorizontalAlignment(Element.ALIGN_LEFT);
            cell.setPadding(4f);
            table.addCell(cell);
        }
    }

    private PdfPCell bodyCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, BODY_FONT));
        cell.setPadding(4f);
        return cell;
    }

    private Paragraph spacer() {
        Paragraph paragraph = new Paragraph(" ");
        paragraph.setSpacingAfter(8f);
        return paragraph;
    }

    private String formatCurrency(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return CURRENCY.format(value);
    }

    private String formatOptionalCurrency(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            return "—";
        }
        return formatCurrency(value);
    }

    private String formatWorkType(String workType) {
        if (workType == null || workType.isEmpty()) {
            return "—";
        }
        return workType.charAt(0) + workType.substring(1).toLowerCase();
    }
}
