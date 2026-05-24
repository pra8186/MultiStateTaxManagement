package com.capstoneproject.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TaxReportWorkDayEntryDetail(
        UUID entryId,
        BigDecimal income,
        LocalDate startDate,
        LocalDate endDate,
        long daysWorked,
        String workingStateCode,
        String workingStateName,
        String homeStateCode,
        String homeStateName,
        String workType,
        int taxYear
) {}
