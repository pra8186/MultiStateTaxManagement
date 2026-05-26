package com.capstoneproject.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "chat.history")
public record ChatProperties(
        int maxMessages,
        int ttlDays
) {
    public ChatProperties {
        if (maxMessages <= 0) {
            maxMessages = 50;
        }
        if (ttlDays <= 0) {
            ttlDays = 30;
        }
    }
}
