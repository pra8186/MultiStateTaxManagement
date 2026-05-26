package com.capstoneproject.service;

import com.capstoneproject.config.AnthropicProperties;
import com.capstoneproject.dto.ChatMessageDto;
import com.capstoneproject.dto.ChatRequest;
import com.capstoneproject.dto.ChatResponse;
import com.capstoneproject.exception.ChatServiceException;
import com.capstoneproject.service.chat.ChatAgentManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final AnthropicProperties properties;
    private final ChatAgentManager chatAgentManager;
    private final ChatHistoryRedisStore chatHistoryStore;

    public ChatService(
            AnthropicProperties properties,
            ChatAgentManager chatAgentManager,
            ChatHistoryRedisStore chatHistoryStore) {
        this.properties = properties;
        this.chatAgentManager = chatAgentManager;
        this.chatHistoryStore = chatHistoryStore;
    }

    public List<ChatMessageDto> getHistory(UUID userId, int taxYear) {
        return chatHistoryStore.getHistory(userId, taxYear);
    }

    public ChatResponse chat(UUID userId, ChatRequest request) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new ChatServiceException("Chat is not configured. Please contact support.");
        }

        int taxYear = request.taxYear();
        List<ChatMessageDto> history = chatHistoryStore.getHistory(userId, taxYear);
        ChatRequest agentRequest = new ChatRequest(request.message(), history, taxYear);

        try {
            String reply = chatAgentManager.run(userId, agentRequest);
            chatHistoryStore.appendExchange(
                    userId,
                    taxYear,
                    new ChatMessageDto("user", request.message()),
                    new ChatMessageDto("assistant", reply));
            log.info(
                    "Chat reply generated chatId={} replyLength={}",
                    ChatHistoryRedisStore.chatId(userId, taxYear),
                    reply.length());
            return new ChatResponse(reply);
        } catch (ChatServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Chat request failed chatId={}", ChatHistoryRedisStore.chatId(userId, taxYear), ex);
            throw new ChatServiceException("Unable to get a response from the assistant. Please try again.", ex);
        }
    }
}
