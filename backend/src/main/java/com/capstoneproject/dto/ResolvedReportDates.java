package com.capstoneproject.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ResolvedReportDates(
        UUID userId,
        LocalDate startDate,
        LocalDate endDate
) {}
