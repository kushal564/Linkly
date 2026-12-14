package com.linkly.dto.analytics;

import com.linkly.dto.url.UrlResponse;

import java.util.List;

public record UrlAnalyticsResponse(
        UrlResponse url,
        long totalClicks,
        long uniqueVisitors,
        List<DimensionMetricDto> deviceDistribution,
        List<DimensionMetricDto> browserDistribution,
        List<DimensionMetricDto> osDistribution,
        List<DimensionMetricDto> referrerDistribution,
        List<DimensionMetricDto> countryDistribution
) {
}
