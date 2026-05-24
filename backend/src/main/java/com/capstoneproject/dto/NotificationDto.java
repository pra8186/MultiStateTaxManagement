package com.capstoneproject.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationDto(
        String id,
        UUID userId,
        String type,
        String message,
        boolean read,
        LocalDateTime createdAt
) {}