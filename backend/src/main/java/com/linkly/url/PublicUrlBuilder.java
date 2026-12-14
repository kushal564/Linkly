package com.linkly.url;

import com.linkly.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PublicUrlBuilder {

    private final AppProperties appProperties;

    public String getNormalizedBaseUrl() {
        String raw = appProperties.getPublicBaseUrl();
        if (raw == null || raw.isBlank()) {
            throw new IllegalStateException("app.public-base-url must not be blank");
        }
        return raw.trim().replaceAll("/+$", "");
    }

    public String buildShortUrl(String shortCode) {
        if (shortCode == null || shortCode.isBlank()) {
            throw new IllegalArgumentException("shortCode must not be blank");
        }
        String normalizedCode = shortCode.trim().replaceAll("^/+", "");
        return getNormalizedBaseUrl() + "/" + normalizedCode;
    }
}
