package com.capstoneproject.dto;

/**
 * Per-state (and TOTAL) salary allocation row for
 * {@link com.capstoneproject.service.TaxFilingPrepService} output.
 */
public record TaxFilingPrepSalaryAllocationRow(
        String stateCode,
        String stateName,
        String days,
        String daysPercent,
        String allocatedIncome,
        String incomePercent
) {}