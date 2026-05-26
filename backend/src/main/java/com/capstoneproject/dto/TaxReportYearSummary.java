package com.capstoneproject.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaxReportYearSummary(
        int taxYear,
        UUID profileId,
        BigDecimal totalIncome,
        BigDecimal totalTaxDeducted,
        BigDecimal netIncomeAfterTax,
        BigDecimal federalTax,
        List<TaxReportStateSummary> states,
        List<ReciprocityCreditDetail> reciprocityCredits
) {}
