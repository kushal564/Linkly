package com.linkly.dto.url;

import jakarta.validation.constraints.Size;

import java.time.Instant;

public record UpdateUrlRequest(
        @Size(max = 2048, message = "URL must not exceed 2048 characters")
        String originalUrl,

        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        Instant expiresAt,

        Boolean clearExpiration,

        Boolean active
) {
}
