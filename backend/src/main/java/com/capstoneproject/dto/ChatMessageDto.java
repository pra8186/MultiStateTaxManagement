package com.capstoneproject.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatMessageDto(
        @NotBlank(message = "Role is required")
        @Pattern(regexp = "user|assistant", message = "Role must be user or assistant")
        String role,

        @NotBlank(message = "Content is required")
        @Size(max = 8000, message = "Content must not exceed 8000 characters")
        String content
) {
}
