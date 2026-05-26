package com.capstoneproject.dto;

/**
 * Reciprocity credit row for
 * {@link com.capstoneproject.service.TaxFilingPrepService} output.
 */
public record TaxFilingPrepReciprocityRow(
        String homeState,
        String workState,
        String creditType,
        String taxPaidToWorkState,
        String creditAmount
) {}