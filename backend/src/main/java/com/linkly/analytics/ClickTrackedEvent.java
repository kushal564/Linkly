package com.linkly.analytics;

import java.time.Instant;
import java.util.UUID;

public record ClickTrackedEvent(
        UUID shortUrlId,
        String clientIp,
        String userAgent,
        String referrer,
        String countryHeader,
        Instant clickedAt
) {
}
