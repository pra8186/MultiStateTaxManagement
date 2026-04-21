package com.capstoneproject.dto;

/**
 * Single-row profile summary for {@link com.capstoneproject.service.TaxFilingPrepService} output.
 */
public record TaxFilingPrepProfileRow(
        String profileId,
        String taxYear,
        String filingStatus,
        String homeState,
        String dependentCount
) {}