package com.capstoneproject.dto;

import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        boolean hasTaxProfile
) {
}