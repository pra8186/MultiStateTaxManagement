package com.capstoneproject.service;

import com.capstoneproject.dto.TaxReportResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaxReportPdfServiceTest {

  private final TaxReportPdfService service = new TaxReportPdfService();

  @Test
  void generatesPdfBytesAndFileName() {
    LocalDate start = LocalDate.of(2025, 1, 1);
    LocalDate end = LocalDate.of(2025, 6, 30);
    TaxReportResult report = new TaxReportResult(
        start,
        end,
        Collections.emptyList(),
        new BigDecimal("1000.00"),
        new BigDecimal("100.00"),
        new BigDecimal("900.00"),
        Collections.emptyList());

    byte[] pdf = service.generatePdf(report);

    assertTrue(pdf.length > 0);
    assertEquals("Report_2025-01-01_2025-06-30.pdf", service.buildFileName(report));
  }
}
