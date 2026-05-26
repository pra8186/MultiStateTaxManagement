package com.capstoneproject.service;

import com.capstoneproject.dto.NotificationDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final String KEY_PREFIX = "notifications:";
    private static final int MAX_NOTIFICATIONS = 10;
    private static final Duration TTL = Duration.ofDays(30);

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    public NotificationService(RedisTemplate<String, Object> redisTemplate,
                               ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(UUID userId, String type, String message) {
        String key = KEY_PREFIX + userId;

        NotificationDto newNotif = new NotificationDto(
                UUID.randomUUID().toString(),
                userId,
                type,
                message,
                false,
                LocalDateTime.now()
        );

        List<NotificationDto> current = getList(key);
        current.add(0, newNotif);

        if (current.size() > MAX_NOTIFICATIONS) {
            current = current.subList(0, MAX_NOTIFICATIONS);
        }

        redisTemplate.opsForValue().set(key, current, TTL);
        log.info("Notification saved to Redis for user: {} type: {}", userId, type);
    }

    public List<NotificationDto> getLast10(UUID userId) {
        return getList(KEY_PREFIX + userId);
    }

    public void markAllRead(UUID userId) {
        String key = KEY_PREFIX + userId;
        List<NotificationDto> current = getList(key);

        if (current.isEmpty()) {
            return;
        }

        List<NotificationDto> updated = current.stream()
                .map(n -> new NotificationDto(
                        n.id(), n.userId(), n.type(),
                        n.message(), true, n.createdAt()))
                .toList();

        redisTemplate.opsForValue().set(key, updated, TTL);
    }

    @SuppressWarnings("unchecked")
    private List<NotificationDto> getList(String key) {
        Object raw = redisTemplate.opsForValue().get(key);
        if (raw == null) {
            return new ArrayList<>();
        }
        try {
            return (List<NotificationDto>) objectMapper.convertValue(
                    raw,
                    objectMapper.getTypeFactory()
                            .constructCollectionType(List.class, NotificationDto.class));
        } catch (Exception e) {
            log.warn("Failed to deserialize notifications from Redis for key: {}", key);
            return new ArrayList<>();
        }
    }
}