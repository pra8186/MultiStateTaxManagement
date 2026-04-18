package com.capstoneproject.dto;

import java.math.BigDecimal;

/**
 * One row per state income bracket (threshold/rule fields repeated per bracket row).
 */
public record StateTaxRateThresholdRow(
        String stateCode,
        String stateName,
        String filingThresholdDays,
        String bracketType,
        BigDecimal incomeMin,
        BigDecimal incomeMax,
        BigDecimal rate
) {}
