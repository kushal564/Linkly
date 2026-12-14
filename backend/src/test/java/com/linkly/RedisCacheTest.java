package com.linkly;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.linkly.config.AppProperties;
import com.linkly.entity.ShortUrl;
import com.linkly.redirect.CachedUrlEntry;
import com.linkly.service.CacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedisCacheTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private CacheService cacheService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        AppProperties properties = new AppProperties();
        properties.getCache().setEnabled(true);
        properties.getCache().setDefaultTtlSeconds(3600);
        cacheService = new CacheService(redisTemplate, objectMapper, properties);
    }

    @Test
    void returnsCacheHitWhenEntryPresentAndValid() throws Exception {
        UUID id = UUID.randomUUID();
        CachedUrlEntry entry = new CachedUrlEntry(id, "https://example.com", Instant.now().plus(1, ChronoUnit.HOURS));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("linkly:url:abc123")).thenReturn(objectMapper.writeValueAsString(entry));

        Optional<CachedUrlEntry> result = cacheService.getCachedUrl("abc123");

        assertThat(result).isPresent();
        assertThat(result.get().originalUrl()).isEqualTo("https://example.com");
    }

    @Test
    void doesNotCacheDisabledOrExpiredLinks() {
        ShortUrl disabled = ShortUrl.builder()
                .id(UUID.randomUUID())
                .shortCode("dis1")
                .originalUrl("https://example.com")
                .active(false)
                .build();
        ShortUrl expired = ShortUrl.builder()
                .id(UUID.randomUUID())
                .shortCode("exp1")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(Instant.now().minus(5, ChronoUnit.MINUTES))
                .build();

        cacheService.cacheUrl(disabled);
        cacheService.cacheUrl(expired);

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void cachesActiveUrlWithAlignedTtl() {
        ShortUrl active = ShortUrl.builder()
                .id(UUID.randomUUID())
                .shortCode("ok123")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(Instant.now().plus(600, ChronoUnit.SECONDS))
                .build();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        cacheService.cacheUrl(active);

        verify(valueOperations).set(eq("linkly:url:ok123"), anyString(), argThat((Duration d) -> d.getSeconds() <= 600 && d.getSeconds() > 500));
    }

    @Test
    void fallsBackGracefullyWhenRedisIsDown() {
        when(redisTemplate.opsForValue()).thenThrow(new RedisConnectionFailureException("Redis down"));

        Optional<CachedUrlEntry> result = cacheService.getCachedUrl("abc123");

        assertThat(result).isEmpty();
    }
}
