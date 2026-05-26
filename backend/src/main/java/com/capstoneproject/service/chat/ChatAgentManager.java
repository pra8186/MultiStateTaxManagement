package com.capstoneproject.service.chat;

import com.capstoneproject.config.AnthropicProperties;
import com.capstoneproject.dto.ChatMessageDto;
import com.capstoneproject.dto.ChatRequest;
import com.capstoneproject.exception.ChatServiceException;
import com.capstoneproject.service.chat.tool.ChatTool;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ChatAgentManager {

    private static final Logger log = LoggerFactory.getLogger(ChatAgentManager.class);
    private static final int MAX_TOOL_ROUNDS = 4;

    private static final String METHODOLOGY_RESOURCE = "chat/tax-computation-methodology.md";
    private static final String TAX_METHODOLOGY = loadMethodology();

    private static final String SYSTEM_PROMPT_PREFIX = """
            You are Tax Buddy, a helpful assistant for StateTrack, a multi-state tax tracking web application.
            Help users understand their tax dashboard, work log entries, filing status across states,
            and general navigation of the app. Be concise and friendly.
            Do not provide legal or professional tax advice; suggest consulting a tax professional
            for filing decisions. Never invent tax numbers—use get_tax_compute when factual data is needed.

            How StateTrack computes tax (reference):
            """;

    private static final String SYSTEM_PROMPT_SUFFIX = """

            The user's dashboard is currently showing tax year %d. When calling get_tax_compute, \
            use that year unless the user explicitly asks for a different year.
            """;

    private final RestClient anthropicRestClient;
    private final AnthropicProperties properties;
    private final ChatToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;

    public ChatAgentManager(
            @Qualifier("anthropicRestClient") RestClient anthropicRestClient,
            AnthropicProperties properties,
            ChatToolRegistry toolRegistry,
            ObjectMapper objectMapper) {
        this.anthropicRestClient = anthropicRestClient;
        this.properties = properties;
        this.toolRegistry = toolRegistry;
        this.objectMapper = objectMapper;
    }

    public String run(UUID userId, ChatRequest request) {
        List<Object> conversation = buildConversationMessages(request);
        String systemPrompt = buildSystemPrompt(request.taxYear());

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            AnthropicApiResponse response = invokeAnthropic(systemPrompt, conversation);
            if (!"tool_use".equals(response.stopReason())) {
                return extractTextReply(response);
            }

            List<AnthropicContentBlock> blocks = response.content() != null ? response.content() : List.of();
            conversation.add(Map.of("role", "assistant", "content", toContentPayload(blocks)));

            List<Map<String, Object>> toolResults = executeToolUses(userId, request.taxYear(), blocks);
            if (toolResults.isEmpty()) {
                throw new ChatServiceException("Assistant requested tools but none could be executed.");
            }
            conversation.add(Map.of("role", "user", "content", toolResults));
            log.info("Chat agent executed {} tool(s) for userId={} round={}", toolResults.size(), userId, round + 1);
        }

        throw new ChatServiceException("Assistant could not finish after tool calls. Please try again.");
    }

    private static String buildSystemPrompt(int taxYear) {
        return (SYSTEM_PROMPT_PREFIX + TAX_METHODOLOGY + SYSTEM_PROMPT_SUFFIX.formatted(taxYear)).trim();
    }

    private static String loadMethodology() {
        try {
            ClassPathResource resource = new ClassPathResource(METHODOLOGY_RESOURCE);
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            log.warn("Failed to load tax methodology for system prompt", ex);
            return "Tax computation methodology is unavailable.";
        }
    }

    private List<Object> buildConversationMessages(ChatRequest request) {
        List<ChatMessageDto> trimmed = ChatHistoryTrimmer.trimToTokenBudget(
                request.history(),
                properties.contextTokenBudget());

        List<Object> messages = new ArrayList<>(trimmed.size() + 1);
        for (ChatMessageDto item : trimmed) {
            messages.add(Map.of("role", item.role(), "content", item.content()));
        }
        messages.add(Map.of("role", "user", "content", request.message()));
        return messages;
    }

    private AnthropicApiResponse invokeAnthropic(String systemPrompt, List<Object> messages) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.model());
        body.put("max_tokens", properties.maxTokens());
        body.put("system", systemPrompt);
        body.put("messages", messages);
        body.put("tools", toolRegistry.anthropicToolDefinitions());

        try {
            return anthropicRestClient.post()
                    .uri("/v1/messages")
                    .body(body)
                    .retrieve()
                    .body(AnthropicApiResponse.class);
        } catch (RestClientResponseException ex) {
            log.error("Anthropic API error status={}", ex.getStatusCode(), ex);
            throw new ChatServiceException("Unable to get a response from the assistant. Please try again.", ex);
        }
    }

    private List<Map<String, Object>> executeToolUses(
            UUID userId,
            int dashboardTaxYear,
            List<AnthropicContentBlock> blocks) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (AnthropicContentBlock block : blocks) {
            if (block == null || !"tool_use".equals(block.type())) {
                continue;
            }
            ChatTool tool = toolRegistry.require(block.name());
            Map<String, Object> input = parseToolInput(block.input());
            String resultContent = tool.execute(userId, dashboardTaxYear, input);
            results.add(Map.of(
                    "type", "tool_result",
                    "tool_use_id", block.id(),
                    "content", resultContent));
        }
        return results;
    }

    private Map<String, Object> parseToolInput(Object rawInput) {
        if (rawInput == null) {
            return Map.of();
        }
        return objectMapper.convertValue(rawInput, new TypeReference<>() {
        });
    }

    private static List<Map<String, Object>> toContentPayload(List<AnthropicContentBlock> blocks) {
        List<Map<String, Object>> payload = new ArrayList<>();
        for (AnthropicContentBlock block : blocks) {
            if (block == null) {
                continue;
            }
            if ("text".equals(block.type()) && block.text() != null) {
                payload.add(Map.of("type", "text", "text", block.text()));
            } else if ("tool_use".equals(block.type())) {
                Map<String, Object> toolUse = new LinkedHashMap<>();
                toolUse.put("type", "tool_use");
                toolUse.put("id", block.id());
                toolUse.put("name", block.name());
                toolUse.put("input", block.input() != null ? block.input() : Map.of());
                payload.add(toolUse);
            }
        }
        return payload;
    }

    private static String extractTextReply(AnthropicApiResponse response) {
        if (response == null || response.content() == null) {
            throw new ChatServiceException("Assistant returned an empty response.");
        }
        StringBuilder text = new StringBuilder();
        for (AnthropicContentBlock block : response.content()) {
            if (block != null && "text".equals(block.type()) && block.text() != null && !block.text().isBlank()) {
                if (!text.isEmpty()) {
                    text.append("\n");
                }
                text.append(block.text().trim());
            }
        }
        if (text.isEmpty()) {
            throw new ChatServiceException("Assistant returned an empty response.");
        }
        return text.toString();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AnthropicApiResponse(
            List<AnthropicContentBlock> content,
            @JsonProperty("stop_reason") String stopReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AnthropicContentBlock(
            String type,
            String text,
            String id,
            String name,
            Object input) {
    }
}
