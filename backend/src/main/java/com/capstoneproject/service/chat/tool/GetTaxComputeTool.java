package com.capstoneproject.service.chat.tool;

import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.service.TaxComputationService;
import com.capstoneproject.service.TaxComputeChatContextFormatter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class GetTaxComputeTool implements ChatTool {

    public static final String TOOL_NAME = "get_tax_compute";

    private final TaxComputationService taxComputationService;
    private final ObjectMapper objectMapper;

    public GetTaxComputeTool(TaxComputationService taxComputationService, ObjectMapper objectMapper) {
        this.taxComputationService = taxComputationService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return """
                Fetches the authenticated user's tax computation (JSON) for a tax year—their actual numbers.
                Call for liability, effective rate, state breakdown, reciprocity credits, thresholds, etc.
                Use the system prompt methodology to explain why those numbers were produced.
                Do not invent figures; do not call for unrelated app navigation help.
                """;
    }

    @Override
    public Map<String, Object> inputSchema() {
        Map<String, Object> yearProperty = new LinkedHashMap<>();
        yearProperty.put("type", "integer");
        yearProperty.put("description", "Tax year to compute. Defaults to the dashboard selected year.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("year", yearProperty);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        return schema;
    }

    @Override
    public String execute(UUID userId, int dashboardTaxYear, Map<String, Object> input) {
        int year = resolveYear(input, dashboardTaxYear);
        try {
            TaxComputationResult result = taxComputationService.computeForUser(userId, year);
            return TaxComputeChatContextFormatter.format(result, objectMapper);
        } catch (RuntimeException ex) {
            return "{\"error\":\"" + escape(ex.getMessage()) + "\",\"year\":" + year + "}";
        }
    }

    private static int resolveYear(Map<String, Object> input, int dashboardTaxYear) {
        if (input == null || !input.containsKey("year") || input.get("year") == null) {
            return dashboardTaxYear;
        }
        Object raw = input.get("year");
        if (raw instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(raw.toString());
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
