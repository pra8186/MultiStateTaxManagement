package com.capstoneproject.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ChatRequest(
        @NotBlank(message = "Message is required")
        @Size(max = 4000, message = "Message must not exceed 4000 characters")
        String message,

        /**
         * Ignored by the server; conversation history is loaded from Redis per authenticated user.
         */
        @Valid
        @Size(max = 50, message = "History must not exceed 50 messages")
        List<ChatMessageDto> history,

        @Min(value = 2000, message = "Tax year must be 2000 or later")
        @Max(value = 2100, message = "Tax year must be 2100 or earlier")
        Integer taxYear
) {
    public ChatRequest {
        if (history == null) {
            history = List.of();
        }
    }

    @AssertTrue(message = "taxYear is required for dashboard chat")
    public boolean isTaxYearPresent() {
        return taxYear != null;
    }
}
