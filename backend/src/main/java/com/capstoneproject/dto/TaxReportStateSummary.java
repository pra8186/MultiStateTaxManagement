package com.capstoneproject.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaxReportStateSummary(
        String stateCode,
        String stateName,
        BigDecimal stateTaxDeducted,
        BigDecimal standardDeduction,
        BigDecimal dependentExemption,
        BigDecimal reciprocityCredit
) {}
