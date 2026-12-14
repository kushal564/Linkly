package com.linkly.service;

import com.linkly.dto.common.PageResponse;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.dto.url.UpdateUrlRequest;
import com.linkly.dto.url.UrlResponse;
import com.linkly.entity.ShortUrl;
import com.linkly.entity.User;
import com.linkly.exception.BadRequestException;
import com.linkly.exception.ConflictException;
import com.linkly.exception.ForbiddenException;
import com.linkly.exception.ResourceNotFoundException;
import com.linkly.mapper.UrlMapper;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.security.SecurityUtils;
import com.linkly.url.UrlValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlService {

    private final ShortUrlRepository shortUrlRepository;
    private final ClickEventRepository clickEventRepository;
    private final UserService userService;
    private final ShortCodeGeneratorService shortCodeGeneratorService;
    private final UrlValidator urlValidator;
    private final UrlMapper urlMapper;
    private final CacheService cacheService;
    private final PlatformTransactionManager transactionManager;

    public UrlResponse createUrl(UUID userId, CreateUrlRequest request) {
        User owner = userService.findByIdOrThrow(userId);
        return createShortUrlInternal(owner, request);
    }

    public UrlResponse createPublicUrl(CreateUrlRequest request) {
        CreateUrlRequest boundedRequest = new CreateUrlRequest(
                request.originalUrl(),
                request.customAlias(),
                request.title(),
                request.description(),
                request.expiresAt() != null ? request.expiresAt() : Instant.now().plus(7, ChronoUnit.DAYS)
        );
        return createShortUrlInternal(null, boundedRequest);
    }

    private UrlResponse createShortUrlInternal(User owner, CreateUrlRequest request) {
        String normalizedUrl = urlValidator.validateAndNormalizeUrl(request.originalUrl());
        String customAlias = urlValidator.validateCustomAlias(request.customAlias());

        if (request.expiresAt() != null && !request.expiresAt().isAfter(Instant.now())) {
            throw new BadRequestException("Expiration date must be in the future");
        }

        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        if (customAlias != null) {
            if (shortUrlRepository.existsByShortCode(customAlias)) {
                throw new ConflictException("Custom alias '" + customAlias + "' is already in use");
            }
            ShortUrl entity = buildEntity(owner, normalizedUrl, customAlias, customAlias, request);
            try {
                ShortUrl saved = txTemplate.execute(status -> shortUrlRepository.saveAndFlush(entity));
                if (saved != null) {
                    cacheService.cacheUrl(saved);
                    log.info("Created short URL shortCode={} userId={}", saved.getShortCode(), owner != null ? owner.getId() : "guest");
                    return urlMapper.toDto(saved);
                }
            } catch (DataIntegrityViolationException ex) {
                throw new ConflictException("Custom alias '" + customAlias + "' is already in use");
            }
        }

        for (int attempt = 0; attempt < 5; attempt++) {
            String generatedCode = shortCodeGeneratorService.generateUniqueCode();
            ShortUrl entity = buildEntity(owner, normalizedUrl, generatedCode, null, request);
            try {
                ShortUrl saved = txTemplate.execute(status -> shortUrlRepository.saveAndFlush(entity));
                if (saved != null) {
                    cacheService.cacheUrl(saved);
                    log.info("Created short URL shortCode={} userId={}", saved.getShortCode(), owner != null ? owner.getId() : "guest");
                    return urlMapper.toDto(saved);
                }
            } catch (DataIntegrityViolationException ignored) {
                // Isolated REQUIRES_NEW transaction rolled back cleanly; retry with a new short code
            }
        }

        throw new IllegalStateException("Could not persist unique short URL after retries");
    }

    private ShortUrl buildEntity(
            User owner,
            String normalizedUrl,
            String shortCode,
            String customAlias,
            CreateUrlRequest request
    ) {
        return ShortUrl.builder()
                .originalUrl(normalizedUrl)
                .shortCode(shortCode)
                .customAlias(customAlias)
                .title(trimToNull(request.title()))
                .description(trimToNull(request.description()))
                .expiresAt(request.expiresAt())
                .active(true)
                .clickCount(0L)
                .user(owner)
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<UrlResponse> getUserUrls(UUID userId, String search, String status, Pageable pageable) {
        String normalizedSearch = search != null ? search.trim() : null;
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "ALL";
        Page<ShortUrl> page = shortUrlRepository.findUserUrlsFiltered(
                userId,
                normalizedSearch,
                normalizedStatus,
                Instant.now(),
                pageable
        );
        return PageResponse.from(page, urlMapper::toDto);
    }

    @Transactional(readOnly = true)
    public UrlResponse getUrlById(UUID requesterId, UUID urlId) {
        ShortUrl shortUrl = findOwnedOrAdminUrl(requesterId, urlId);
        return urlMapper.toDto(shortUrl);
    }

    @Transactional
    public UrlResponse updateUrl(UUID requesterId, UUID urlId, UpdateUrlRequest request) {
        ShortUrl shortUrl = findOwnedOrAdminUrl(requesterId, urlId);

        if (request.originalUrl() != null && !request.originalUrl().isBlank()) {
            shortUrl.setOriginalUrl(urlValidator.validateAndNormalizeUrl(request.originalUrl()));
        }
        if (request.title() != null) {
            shortUrl.setTitle(trimToNull(request.title()));
        }
        if (request.description() != null) {
            shortUrl.setDescription(trimToNull(request.description()));
        }
        if (Boolean.TRUE.equals(request.clearExpiration())) {
            shortUrl.setExpiresAt(null);
        } else if (request.expiresAt() != null) {
            if (!request.expiresAt().isAfter(Instant.now())) {
                throw new BadRequestException("Expiration date must be in the future");
            }
            shortUrl.setExpiresAt(request.expiresAt());
        }
        if (request.active() != null) {
            shortUrl.setActive(request.active());
        }

        ShortUrl updated = shortUrlRepository.save(shortUrl);
        cacheService.evictUrl(updated.getShortCode());
        if (updated.isActive() && !updated.isExpired()) {
            cacheService.cacheUrl(updated);
        }
        log.info("Updated short URL id={} shortCode={}", updated.getId(), updated.getShortCode());
        return urlMapper.toDto(updated);
    }

    @Transactional
    public UrlResponse updateUrlStatus(UUID requesterId, UUID urlId, boolean active) {
        ShortUrl shortUrl = findOwnedOrAdminUrl(requesterId, urlId);
        shortUrl.setActive(active);
        ShortUrl updated = shortUrlRepository.save(shortUrl);

        cacheService.evictUrl(updated.getShortCode());
        if (active && !updated.isExpired()) {
            cacheService.cacheUrl(updated);
        }
        log.info("Updated status for short URL id={} active={}", updated.getId(), active);
        return urlMapper.toDto(updated);
    }

    @Transactional
    public void deleteUrl(UUID requesterId, UUID urlId) {
        ShortUrl shortUrl = findOwnedOrAdminUrl(requesterId, urlId);
        String shortCode = shortUrl.getShortCode();
        clickEventRepository.deleteByShortUrlId(shortUrl.getId());
        shortUrlRepository.delete(shortUrl);
        cacheService.evictUrl(shortCode);
        log.info("Deleted short URL id={} shortCode={}", urlId, shortCode);
    }

    @Transactional(readOnly = true)
    public ShortUrl findOwnedOrAdminUrl(UUID requesterId, UUID urlId) {
        ShortUrl shortUrl = shortUrlRepository.findById(urlId)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found"));
        boolean isOwner = shortUrl.getUserId() != null && shortUrl.getUserId().equals(requesterId);
        if (!isOwner && !SecurityUtils.isAdmin()) {
            throw new ForbiddenException("You do not have permission to access this link");
        }
        return shortUrl;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
