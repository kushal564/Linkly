package com.linkly.dto.admin;

import com.linkly.dto.url.UrlResponse;

import java.util.List;

public record AdminOverviewResponse(
        long totalUsers,
        long totalLinks,
        long activeLinks,
        long disabledLinks,
        long expiredLinks,
        long totalClicks,
        long clicksLast24Hours,
        List<UrlResponse> topLinks
) {
}
