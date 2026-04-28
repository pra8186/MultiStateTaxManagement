package com.capstoneproject.dto;

import java.util.List;

/**
 * JSON payload for a user's tax overview (summary plus per-state thresholds and brackets).
 */
public record UserTaxOverviewResponse(
        UserTaxOverviewSummaryRow summary,
        List<StateTaxRateThresholdRow> perStateRatesAndThresholds
) {}
