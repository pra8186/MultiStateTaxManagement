package com.capstoneproject.dto;

import java.util.UUID;

public record NotificationMessage(
        UUID userId,
        String type,
        String message
) {}