package com.linkly.dto.analytics;

import com.linkly.dto.url.UrlResponse;

import java.util.List;

public record DashboardOverviewResponse(
        long totalLinks,
        long totalClicks,
        long activeLinks,
        long expiredLinks,
        long uniqueVisitors,
        List<UrlResponse> topPerformingLinks,
        List<UrlResponse> recentLinks,
        List<TimelinePointDto> clickActivity,
        List<DimensionMetricDto> deviceDistribution,
        List<DimensionMetricDto> browserDistribution,
        List<DimensionMetricDto> referrerDistribution
) {
}
