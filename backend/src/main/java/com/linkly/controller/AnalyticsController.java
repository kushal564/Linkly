package com.linkly.controller;

import com.linkly.dto.analytics.DashboardOverviewResponse;
import com.linkly.dto.analytics.TimelinePointDto;
import com.linkly.dto.analytics.UrlAnalyticsResponse;
import com.linkly.dto.common.ApiResponse;
import com.linkly.dto.url.UrlResponse;
import com.linkly.security.SecurityUtils;
import com.linkly.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Dashboard overview, link-level metrics, timelines, and top-performing URLs")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/overview")
    @Operation(summary = "Get dashboard analytics overview for the authenticated user")
    public ResponseEntity<ApiResponse<DashboardOverviewResponse>> getOverview(
            @RequestParam(defaultValue = "14") int days
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getUserOverview(SecurityUtils.requireCurrentUserId(), days)
        ));
    }

    @GetMapping("/urls/{id}")
    @Operation(summary = "Get detailed analytics for a specific shortened URL")
    public ResponseEntity<ApiResponse<UrlAnalyticsResponse>> getUrlAnalytics(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getUrlAnalytics(SecurityUtils.requireCurrentUserId(), id)
        ));
    }

    @GetMapping("/urls/{id}/timeline")
    @Operation(summary = "Get daily click and unique visitor timeline for a shortened URL")
    public ResponseEntity<ApiResponse<List<TimelinePointDto>>> getUrlTimeline(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "30") int days
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getUrlTimeline(SecurityUtils.requireCurrentUserId(), id, days)
        ));
    }

    @GetMapping("/top-links")
    @Operation(summary = "Get top-performing shortened links for the authenticated user")
    public ResponseEntity<ApiResponse<List<UrlResponse>>> getTopLinks(
            @RequestParam(defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getTopLinks(SecurityUtils.requireCurrentUserId(), limit)
        ));
    }
}
