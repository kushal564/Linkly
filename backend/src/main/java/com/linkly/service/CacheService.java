package com.linkly.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkly.config.AppProperties;
import com.linkly.entity.ShortUrl;
import com.linkly.redirect.CachedUrlEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private static final String URL_KEY_PREFIX = "linkly:url:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    public Optional<CachedUrlEntry> getCachedUrl(String shortCode) {
        if (!appProperties.getCache().isEnabled()) {
            return Optional.empty();
        }
        try {
            String raw = redisTemplate.opsForValue().get(keyFor(shortCode));
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            CachedUrlEntry entry = objectMapper.readValue(raw, CachedUrlEntry.class);
            if (entry.isExpired()) {
                evictUrl(shortCode);
                return Optional.empty();
            }
            return Optional.of(entry);
        } catch (Exception ex) {
            log.warn("Redis read failed for shortCode={}; falling back to PostgreSQL: {}", shortCode, ex.getMessage());
            return Optional.empty();
        }
    }

    public void cacheUrl(ShortUrl shortUrl) {
        if (!appProperties.getCache().isEnabled()) {
            return;
        }
        if (!shortUrl.isActive() || shortUrl.isExpired()) {
            return;
        }
        Duration ttl = computeTtl(shortUrl.getExpiresAt());
        if (ttl.isZero() || ttl.isNegative()) {
            return;
        }
        CachedUrlEntry entry = new CachedUrlEntry(
                shortUrl.getId(),
                shortUrl.getOriginalUrl(),
                shortUrl.getExpiresAt()
        );
        String shortCode = shortUrl.getShortCode();
        runAfterCommit(() -> writeEntry(shortCode, entry, ttl));
    }

    public void evictUrl(String shortCode) {
        if (!appProperties.getCache().isEnabled() || shortCode == null) {
            return;
        }
        runAfterCommit(() -> deleteEntry(shortCode));
    }

    private void writeEntry(String shortCode, CachedUrlEntry entry, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(keyFor(shortCode), json, ttl);
        } catch (Exception ex) {
            log.warn("Redis write failed for shortCode={}: {}", shortCode, ex.getMessage());
        }
    }

    private void deleteEntry(String shortCode) {
        try {
            redisTemplate.delete(keyFor(shortCode));
        } catch (Exception ex) {
            log.warn("Redis delete failed for shortCode={}: {}", shortCode, ex.getMessage());
        }
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private Duration computeTtl(Instant expiresAt) {
        long defaultSeconds = appProperties.getCache().getDefaultTtlSeconds();
        if (expiresAt == null) {
            return Duration.ofSeconds(defaultSeconds);
        }
        long remainingSeconds = Duration.between(Instant.now(), expiresAt).getSeconds();
        if (remainingSeconds <= 0) {
            return Duration.ZERO;
        }
        return Duration.ofSeconds(Math.min(defaultSeconds, remainingSeconds));
    }

    private String keyFor(String shortCode) {
        return URL_KEY_PREFIX + shortCode;
    }
}
