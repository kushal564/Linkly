package com.linkly.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkly.config.AppProperties;
import com.linkly.dto.common.ApiResponse;
import com.linkly.util.IpUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        if (!appProperties.getRateLimit().isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();
        int limit = resolveLimit(method, path);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = IpUtils.extractClientIp(request, appProperties.getSecurity().isTrustProxyHeaders());
        String bucketKey = resolveBucketName(path) + ":" + clientIp;
        long now = System.currentTimeMillis();

        WindowCounter counter = counters.compute(bucketKey, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
                return new WindowCounter(now);
            }
            return existing;
        });

        int currentCount = counter.count.incrementAndGet();
        if (currentCount > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", "60");
            objectMapper.writeValue(
                    response.getWriter(),
                    ApiResponse.error("Too many requests. Please wait a minute and try again.")
            );
            return;
        }

        if (counters.size() > 10_000) {
            long cutoff = Instant.now().toEpochMilli() - WINDOW_MS;
            counters.entrySet().removeIf(entry -> entry.getValue().windowStartMs < cutoff);
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String method, String path) {
        if ("POST".equalsIgnoreCase(method) && path.startsWith("/api/auth/")) {
            return appProperties.getRateLimit().getAuthRequestsPerMinute();
        }
        if ("POST".equalsIgnoreCase(method) && "/api/urls".equals(path)) {
            return appProperties.getRateLimit().getUrlCreateRequestsPerMinute();
        }
        if ("POST".equalsIgnoreCase(method) && "/api/public/shorten".equals(path)) {
            return appProperties.getRateLimit().getPublicShortenRequestsPerMinute();
        }
        return -1;
    }

    private String resolveBucketName(String path) {
        if (path.startsWith("/api/auth/")) {
            return "auth";
        }
        if ("/api/public/shorten".equals(path)) {
            return "public-shorten";
        }
        return "url-create";
    }

    private static final class WindowCounter {
        final long windowStartMs;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowStartMs) {
            this.windowStartMs = windowStartMs;
        }
    }
}
