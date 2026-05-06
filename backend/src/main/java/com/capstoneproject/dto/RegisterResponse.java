package com.capstoneproject.dto;

import com.capstoneproject.entity.Role;
import java.time.LocalDateTime;
import java.util.UUID;

public record RegisterResponse(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        Role role,
        LocalDateTime createdAt
) {}