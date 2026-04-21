package com.capstoneproject.dto;

import java.math.BigDecimal;

public record ReciprocityCreditDetail(
    String homeStateCode,
    String workStateCode,
    String creditType,
    BigDecimal taxPaidToWorkState,
    BigDecimal creditAmount
) {}
