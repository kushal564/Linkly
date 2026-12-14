package com.linkly.service;

import com.linkly.analytics.ClickTrackedEvent;
import com.linkly.config.AppProperties;
import com.linkly.entity.ShortUrl;
import com.linkly.exception.LinkDisabledException;
import com.linkly.exception.LinkExpiredException;
import com.linkly.exception.ResourceNotFoundException;
import com.linkly.redirect.CachedUrlEntry;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedirectService {

    private final CacheService cacheService;
    private final ShortUrlRepository shortUrlRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AppProperties appProperties;

    public String resolveRedirectTarget(String shortCode, HttpServletRequest request) {
        Optional<CachedUrlEntry> cached = cacheService.getCachedUrl(shortCode);
        UUID shortUrlId;
        String targetUrl;

        if (cached.isPresent()) {
            CachedUrlEntry entry = cached.get();
            shortUrlId = entry.id();
            targetUrl = entry.originalUrl();
            log.debug("Redis cache HIT for shortCode={}", shortCode);
        } else {
            log.debug("Redis cache MISS for shortCode={}", shortCode);
            ShortUrl shortUrl = shortUrlRepository.findByShortCode(shortCode)
                    .orElseThrow(() -> new ResourceNotFoundException("This short link does not exist."));

            if (!shortUrl.isActive()) {
                throw new LinkDisabledException("This short link has been disabled by its owner or an administrator.");
            }
            if (shortUrl.isExpired()) {
                throw new LinkExpiredException("This short link has expired and is no longer available.");
            }

            cacheService.cacheUrl(shortUrl);
            shortUrlId = shortUrl.getId();
            targetUrl = shortUrl.getOriginalUrl();
        }

        publishClickEvent(shortUrlId, request);
        return targetUrl;
    }

    private void publishClickEvent(UUID shortUrlId, HttpServletRequest request) {
        String clientIp = IpUtils.extractClientIp(request, appProperties.getSecurity().isTrustProxyHeaders());
        String userAgent = request.getHeader("User-Agent");
        String referrer = request.getHeader("Referer");
        String countryHeader = firstNonBlank(
                request.getHeader("CF-IPCountry"),
                request.getHeader("X-Geo-Country"),
                request.getHeader("X-Country-Code")
        );

        eventPublisher.publishEvent(new ClickTrackedEvent(
                shortUrlId,
                clientIp,
                userAgent,
                referrer,
                countryHeader,
                Instant.now()
        ));
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
