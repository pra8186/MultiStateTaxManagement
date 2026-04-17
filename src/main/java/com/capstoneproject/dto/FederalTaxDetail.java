package com.capstoneproject.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.util.List;

public record FederalTaxDetail(
    BigDecimal grossIncome,
    BigDecimal totalFederalTax,
    BigDecimal effectiveRate,
    @JsonIgnore List<BracketDetail> brackets
) {

    public record BracketDetail(
        BigDecimal rangeMin,
        BigDecimal rangeMax,
        BigDecimal rate,
        BigDecimal taxableInBracket,
        BigDecimal taxForBracket
    ) {}
}
