package com.capstoneproject.service;

import com.capstoneproject.dto.TaxComputationResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Formats {@link TaxComputationResult} as compact JSON for one-turn LLM context injection.
 */
public final class TaxComputeChatContextFormatter {

    private static final int MAX_CONTEXT_CHARS = 6000;

    private TaxComputeChatContextFormatter() {
    }

    public static String format(TaxComputationResult result, ObjectMapper objectMapper) {
        try {
            String json = objectMapper.writeValueAsString(result);
            if (json.length() <= MAX_CONTEXT_CHARS) {
                return json;
            }
            return json.substring(0, MAX_CONTEXT_CHARS)
                    + "\n... (truncated for context limit)";
        } catch (JsonProcessingException ex) {
            return "Tax computation result could not be serialized.";
        }
    }
}
