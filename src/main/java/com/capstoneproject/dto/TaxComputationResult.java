package com.capstoneproject.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record TaxComputationResult(
    UUID profileId,
    int taxYear,
    String filingStatus,
    String homeStateCode,
    int dependentCount,
    BigDecimal totalGrossIncome,
    FederalTaxDetail federal,
    List<StateTaxDetail> states,
    List<ReciprocityCreditDetail> reciprocityCredits,
    BigDecimal totalStateTaxBeforeCredits,
    BigDecimal totalReciprocityCredits,
    BigDecimal totalStateTaxAfterCredits,
    BigDecimal totalTax,
    BigDecimal overallEffectiveRate
) {}
