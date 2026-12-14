package com.linkly.service;

import com.linkly.analytics.ClickTrackedEvent;
import com.linkly.analytics.UserAgentParser;
import com.linkly.analytics.VisitorHashService;
import com.linkly.dto.analytics.*;
import com.linkly.dto.url.UrlResponse;
import com.linkly.entity.ClickEvent;
import com.linkly.entity.ShortUrl;
import com.linkly.mapper.UrlMapper;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.ShortUrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ClickEventRepository clickEventRepository;
    private final ShortUrlRepository shortUrlRepository;
    private final UrlService urlService;
    private final UrlMapper urlMapper;
    private final UserAgentParser userAgentParser;
    private final VisitorHashService visitorHashService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordClick(ClickTrackedEvent event) {
        Optional<ShortUrl> shortUrlOpt = shortUrlRepository.findById(event.shortUrlId());
        if (shortUrlOpt.isEmpty()) {
            return;
        }

        shortUrlRepository.incrementClickCount(event.shortUrlId());

        UserAgentParser.ParsedClientInfo clientInfo = userAgentParser.parse(
                event.userAgent(),
                event.referrer(),
                event.countryHeader()
        );
        String visitorHash = visitorHashService.computeVisitorHash(event.clientIp(), event.userAgent());

        ClickEvent clickEvent = ClickEvent.builder()
                .shortUrl(shortUrlOpt.get())
                .clickedAt(event.clickedAt() != null ? event.clickedAt() : Instant.now())
                .visitorHash(visitorHash)
                .deviceType(clientInfo.deviceType())
                .browser(clientInfo.browser())
                .operatingSystem(clientInfo.operatingSystem())
                .referrer(clientInfo.referrer())
                .country(clientInfo.country())
                .build();

        clickEventRepository.save(clickEvent);
    }

    @Transactional(readOnly = true)
    public DashboardOverviewResponse getUserOverview(UUID userId, int days) {
        int clampedDays = Math.min(Math.max(days, 7), 90);
        Instant now = Instant.now();

        long totalLinks = shortUrlRepository.countByUserId(userId);
        long totalClicks = shortUrlRepository.sumClickCountByUserId(userId);
        long activeLinks = shortUrlRepository.countActiveByUserId(userId, now);
        long expiredLinks = shortUrlRepository.countExpiredByUserId(userId, now);
        long uniqueVisitors = clickEventRepository.countDistinctVisitorsByUserId(userId);

        List<UrlResponse> topLinks = shortUrlRepository
                .findByUserIdOrderByClickCountDesc(userId, PageRequest.of(0, 5))
                .stream()
                .map(urlMapper::toDto)
                .toList();

        List<UrlResponse> recentLinks = shortUrlRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 5))
                .stream()
                .map(urlMapper::toDto)
                .toList();

        LocalDate endDate = LocalDate.now(ZoneOffset.UTC);
        LocalDate startDate = endDate.minusDays(clampedDays - 1L);
        Instant startInstant = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<ClickEventRepository.DailyTimelineAggregate> aggregates =
                clickEventRepository.aggregateDailyTimelineByUserId(userId, startInstant, endInstant);
        List<TimelinePointDto> clickActivity = buildDailyTimeline(aggregates, startDate, endDate);

        return new DashboardOverviewResponse(
                totalLinks,
                totalClicks,
                activeLinks,
                expiredLinks,
                uniqueVisitors,
                topLinks,
                recentLinks,
                clickActivity,
                mapDimensions(clickEventRepository.countDevicesByUserId(userId)),
                mapDimensions(clickEventRepository.countBrowsersByUserId(userId)),
                mapDimensions(clickEventRepository.countReferrersByUserId(userId))
        );
    }

    @Transactional(readOnly = true)
    public UrlAnalyticsResponse getUrlAnalytics(UUID requesterId, UUID urlId) {
        ShortUrl shortUrl = urlService.findOwnedOrAdminUrl(requesterId, urlId);
        long uniqueVisitors = clickEventRepository.countDistinctVisitorsByShortUrlId(urlId);

        return new UrlAnalyticsResponse(
                urlMapper.toDto(shortUrl),
                shortUrl.getClickCount(),
                uniqueVisitors,
                mapDimensions(clickEventRepository.countDevicesByShortUrlId(urlId)),
                mapDimensions(clickEventRepository.countBrowsersByShortUrlId(urlId)),
                mapDimensions(clickEventRepository.countOperatingSystemsByShortUrlId(urlId)),
                mapDimensions(clickEventRepository.countReferrersByShortUrlId(urlId)),
                mapDimensions(clickEventRepository.countCountriesByShortUrlId(urlId))
        );
    }

    @Transactional(readOnly = true)
    public List<TimelinePointDto> getUrlTimeline(UUID requesterId, UUID urlId, int days) {
        urlService.findOwnedOrAdminUrl(requesterId, urlId);
        int clampedDays = Math.min(Math.max(days, 1), 90);
        LocalDate endDate = LocalDate.now(ZoneOffset.UTC);
        LocalDate startDate = endDate.minusDays(clampedDays - 1L);
        Instant startInstant = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<ClickEventRepository.DailyTimelineAggregate> aggregates =
                clickEventRepository.aggregateDailyTimelineByShortUrlId(urlId, startInstant, endInstant);
        return buildDailyTimeline(aggregates, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<UrlResponse> getTopLinks(UUID userId, int limit) {
        int clamped = Math.min(Math.max(limit, 1), 25);
        return shortUrlRepository.findByUserIdOrderByClickCountDesc(userId, PageRequest.of(0, clamped))
                .stream()
                .map(urlMapper::toDto)
                .toList();
    }

    private List<TimelinePointDto> buildDailyTimeline(
            List<ClickEventRepository.DailyTimelineAggregate> aggregates,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Map<LocalDate, TimelinePointDto> byDate = new LinkedHashMap<>();

        long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        for (int i = 0; i < totalDays; i++) {
            LocalDate date = startDate.plusDays(i);
            byDate.put(date, new TimelinePointDto(date.toString(), 0L, 0L));
        }

        for (ClickEventRepository.DailyTimelineAggregate row : aggregates) {
            if (row.getDay() != null && byDate.containsKey(row.getDay())) {
                byDate.put(row.getDay(), new TimelinePointDto(
                        row.getDay().toString(),
                        row.getClicks(),
                        row.getUniqueVisitors()
                ));
            }
        }

        return new ArrayList<>(byDate.values());
    }

    private List<DimensionMetricDto> mapDimensions(List<ClickEventRepository.DimensionCount> rows) {
        return rows.stream()
                .map(r -> new DimensionMetricDto(r.getLabel() != null ? r.getLabel() : "Unknown", r.getCount()))
                .toList();
    }
}
