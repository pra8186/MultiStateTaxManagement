package com.capstoneproject.dto;

/**
 * Federal tax bracket breakdown row for
 * {@link com.capstoneproject.service.TaxFilingPrepService} output.
 */
public record TaxFilingPrepFederalBracketRow(
        String bracketRange,
        String rate,
        String taxableInBracket,
        String taxForBracket
) {}