package com.linkly.dto.analytics;

public record TimelinePointDto(
        String date,
        long clicks,
        long uniqueVisitors
) {
}
