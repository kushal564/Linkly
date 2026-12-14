package com.linkly.mapper;

import com.linkly.dto.url.UrlResponse;
import com.linkly.entity.ShortUrl;
import com.linkly.url.PublicUrlBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UrlMapper {

    private final PublicUrlBuilder publicUrlBuilder;

    public UrlResponse toDto(ShortUrl entity) {
        return toDto(entity, false);
    }

    public UrlResponse toAdminDto(ShortUrl entity) {
        return toDto(entity, true);
    }

    private UrlResponse toDto(ShortUrl entity, boolean includeOwnerEmail) {
        String ownerEmail = null;
        if (includeOwnerEmail) {
            ownerEmail = entity.getUser() != null ? entity.getUser().getEmail() : "Guest";
        }
        UUID resolvedUserId = entity.getUserId() != null
                ? entity.getUserId()
                : (entity.getUser() != null ? entity.getUser().getId() : null);
        return new UrlResponse(
                entity.getId(),
                entity.getOriginalUrl(),
                entity.getShortCode(),
                publicUrlBuilder.buildShortUrl(entity.getShortCode()),
                entity.getCustomAlias(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.isActive(),
                entity.isExpired(),
                entity.getClickCount(),
                resolvedUserId,
                ownerEmail
        );
    }
}
