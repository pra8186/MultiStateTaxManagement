package com.capstoneproject.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TaxReportResult(
        LocalDate startDate,
        LocalDate endDate,
        List<TaxReportWorkDayEntryDetail> workDayEntries,
        BigDecimal totalIncome,
        BigDecimal totalTaxDeducted,
        BigDecimal netIncomeAfterTax,
        List<TaxReportYearSummary> yearSummaries
) {}
