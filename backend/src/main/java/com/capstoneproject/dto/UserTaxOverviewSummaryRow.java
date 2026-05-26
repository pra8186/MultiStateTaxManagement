package com.capstoneproject.dto;

/**
 * Single-row summary for {@link com.capstoneproject.utility.Tableformatter} output.
 */
public record UserTaxOverviewSummaryRow(
        String fullName,
        String primaryState,
        String filingStatus,
        String workStates,
        int taxYear,
        int statesWorkedCount
) {}
