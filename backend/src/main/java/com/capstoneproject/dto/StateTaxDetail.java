package com.capstoneproject.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.util.List;

public record StateTaxDetail(
    String stateCode,
    String stateName,
    BigDecimal stateIncome,
    long daysWorked,
    String bracketType,
    BigDecimal standardDeduction,
    BigDecimal dependentExemption,
    BigDecimal taxableIncome,
    BigDecimal stateTaxBeforeCredits,
    BigDecimal reciprocityCredit,
    BigDecimal stateTaxAfterCredits,
    BigDecimal effectiveRate,
    boolean belowThreshold,
    @JsonIgnore List<FederalTaxDetail.BracketDetail> brackets
) {}
