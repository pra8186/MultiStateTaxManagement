package com.capstoneproject.dto;

/**
 * Per-state (and TOTAL) tax summary row for
 * {@link com.capstoneproject.service.TaxFilingPrepService} output.
 */
public record TaxFilingPrepStateTaxRow(
        String stateCode,
        String stateName,
        String taxableIncome,
        String taxBeforeCredits,
        String reciprocityCredit,
        String taxAfterCredits,
        String effectiveRate
) {}