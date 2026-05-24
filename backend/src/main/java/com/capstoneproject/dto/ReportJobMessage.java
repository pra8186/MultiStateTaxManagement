package com.capstoneproject.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ReportJobMessage(
        UUID userId,
        String type,
        LocalDate startDate,
        LocalDate endDate
) {
    public static final String TYPE_REPORT = "Report";
}
