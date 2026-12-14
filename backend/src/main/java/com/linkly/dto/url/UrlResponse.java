package com.linkly.dto.url;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UrlResponse(
        UUID id,
        String originalUrl,
        String shortCode,
        String shortUrl,
        String customAlias,
        String title,
        String description,
        Instant createdAt,
        Instant expiresAt,
        boolean active,
        boolean expired,
        long clickCount,
        UUID userId,
        String ownerEmail
) {
}
