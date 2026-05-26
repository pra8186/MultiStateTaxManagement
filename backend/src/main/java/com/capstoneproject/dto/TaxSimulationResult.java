package com.capstoneproject.dto;

import java.math.BigDecimal;

public record TaxSimulationResult(
        BigDecimal netIncomeAfterDeductionsAndRelaxations,
        BigDecimal workingStateTaxDeducted,
        BigDecimal centralTaxDeducted
) {}
