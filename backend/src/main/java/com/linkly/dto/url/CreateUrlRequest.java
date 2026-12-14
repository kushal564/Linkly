package com.linkly.dto.url;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateUrlRequest(
        @NotBlank(message = "Original URL is required")
        @Size(max = 2048, message = "URL must not exceed 2048 characters")
        String originalUrl,

        @Size(max = 32, message = "Custom alias must not exceed 32 characters")
        String customAlias,

        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        @Future(message = "Expiration date must be in the future")
        Instant expiresAt
) {
}
