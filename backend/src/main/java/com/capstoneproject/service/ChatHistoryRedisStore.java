package com.capstoneproject.service;

import com.capstoneproject.config.ChatProperties;
import com.capstoneproject.dto.ChatMessageDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ChatHistoryRedisStore {

    private static final Logger log = LoggerFactory.getLogger(ChatHistoryRedisStore.class);
    private static final String KEY_PREFIX = "chat:history:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final ChatProperties chatProperties;
    private final Duration ttl;

    public ChatHistoryRedisStore(
            RedisTemplate<String, Object> redisTemplate,
            ObjectMapper objectMapper,
            ChatProperties chatProperties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.chatProperties = chatProperties;
        this.ttl = Duration.ofDays(chatProperties.ttlDays());
    }

    /**
     * Stable conversation id: one thread per user per dashboard tax year.
     */
    public static String chatId(UUID userId, int taxYear) {
        return userId + ":" + taxYear;
    }

    public List<ChatMessageDto> getHistory(UUID userId, int taxYear) {
        return getList(key(userId, taxYear));
    }

    public void appendExchange(
            UUID userId,
            int taxYear,
            ChatMessageDto userMessage,
            ChatMessageDto assistantMessage) {
        String redisKey = key(userId, taxYear);
        List<ChatMessageDto> current = new ArrayList<>(getList(redisKey));
        current.add(userMessage);
        current.add(assistantMessage);
        if (current.size() > chatProperties.maxMessages()) {
            current = new ArrayList<>(current.subList(current.size() - chatProperties.maxMessages(), current.size()));
        }
        redisTemplate.opsForValue().set(redisKey, current, ttl);
        log.debug("Chat history saved chatId={} messageCount={}", chatId(userId, taxYear), current.size());
    }

    private static String key(UUID userId, int taxYear) {
        return KEY_PREFIX + chatId(userId, taxYear);
    }

    @SuppressWarnings("unchecked")
    private List<ChatMessageDto> getList(String key) {
        Object raw = redisTemplate.opsForValue().get(key);
        if (raw == null) {
            return new ArrayList<>();
        }
        try {
            return (List<ChatMessageDto>) objectMapper.convertValue(
                    raw,
                    objectMapper.getTypeFactory()
                            .constructCollectionType(List.class, ChatMessageDto.class));
        } catch (Exception ex) {
            log.warn("Failed to deserialize chat history from Redis for key: {}", key, ex);
            return new ArrayList<>();
        }
    }
}
