package com.capstoneproject.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateMyTaxProfileRequest(
        @NotBlank(message = "Home state code is required")
        @Pattern(regexp = "[A-Z]{2}", message = "Home state code must be a 2-letter uppercase code")
        String homeStateCode,

        @NotBlank(message = "Filing status is required")
        @Pattern(regexp = "SINGLE|MFJ|MFS|HOH", message = "Filing status must be one of: SINGLE, MFJ, MFS, HOH")
        String filingStatus,

        @NotNull(message = "Dependent count is required")
        @Min(value = 0, message = "Dependent count cannot be negative")
        Integer dependentCount
) {
}