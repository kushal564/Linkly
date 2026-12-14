package com.linkly.service;

import com.linkly.dto.admin.AdminOverviewResponse;
import com.linkly.dto.common.PageResponse;
import com.linkly.dto.url.UrlResponse;
import com.linkly.dto.user.UserDto;
import com.linkly.entity.ShortUrl;
import com.linkly.entity.User;
import com.linkly.exception.ResourceNotFoundException;
import com.linkly.mapper.UrlMapper;
import com.linkly.mapper.UserMapper;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final ShortUrlRepository shortUrlRepository;
    private final ClickEventRepository clickEventRepository;
    private final UserMapper userMapper;
    private final UrlMapper urlMapper;
    private final CacheService cacheService;

    @Transactional(readOnly = true)
    public PageResponse<UserDto> listUsers(String search, Pageable pageable) {
        String normalized = search != null ? search.trim() : null;
        Page<User> users = userRepository.searchUsers(normalized, pageable);
        return PageResponse.from(users, userMapper::toDto);
    }

    @Transactional(readOnly = true)
    public PageResponse<UrlResponse> listAllUrls(String search, String status, Pageable pageable) {
        String normalizedSearch = search != null ? search.trim() : null;
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "ALL";
        Page<ShortUrl> urls = shortUrlRepository.findAdminUrlsFiltered(
                normalizedSearch,
                normalizedStatus,
                Instant.now(),
                pageable
        );
        return PageResponse.from(urls, urlMapper::toAdminDto);
    }

    @Transactional
    public UrlResponse disableUrl(UUID urlId) {
        ShortUrl shortUrl = shortUrlRepository.findById(urlId)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found"));
        shortUrl.setActive(false);
        ShortUrl saved = shortUrlRepository.save(shortUrl);
        cacheService.evictUrl(saved.getShortCode());
        log.info("Admin disabled short URL id={} shortCode={}", saved.getId(), saved.getShortCode());
        return urlMapper.toAdminDto(saved);
    }

    @Transactional
    public UrlResponse enableUrl(UUID urlId) {
        ShortUrl shortUrl = shortUrlRepository.findById(urlId)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found"));
        shortUrl.setActive(true);
        ShortUrl saved = shortUrlRepository.save(shortUrl);
        if (!saved.isExpired()) {
            cacheService.cacheUrl(saved);
        }
        log.info("Admin enabled short URL id={} shortCode={}", saved.getId(), saved.getShortCode());
        return urlMapper.toAdminDto(saved);
    }

    @Transactional
    public void deleteUrl(UUID urlId) {
        ShortUrl shortUrl = shortUrlRepository.findById(urlId)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found"));
        String shortCode = shortUrl.getShortCode();
        clickEventRepository.deleteByShortUrlId(shortUrl.getId());
        shortUrlRepository.delete(shortUrl);
        cacheService.evictUrl(shortCode);
        log.info("Admin deleted short URL id={} shortCode={}", urlId, shortCode);
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse getPlatformOverview() {
        Instant now = Instant.now();
        long totalUsers = userRepository.count();
        long totalLinks = shortUrlRepository.count();
        long activeLinks = shortUrlRepository.countAllActive(now);
        long disabledLinks = shortUrlRepository.countAllDisabled();
        long expiredLinks = shortUrlRepository.countAllExpired(now);
        long totalClicks = shortUrlRepository.sumAllClickCounts();
        long clicksLast24Hours = clickEventRepository.countByClickedAtAfter(now.minus(24, ChronoUnit.HOURS));

        List<UrlResponse> topLinks = shortUrlRepository
                .findAdminUrlsFiltered(null, "ALL", now, PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "clickCount")))
                .getContent()
                .stream()
                .map(urlMapper::toAdminDto)
                .toList();

        return new AdminOverviewResponse(
                totalUsers,
                totalLinks,
                activeLinks,
                disabledLinks,
                expiredLinks,
                totalClicks,
                clicksLast24Hours,
                topLinks
        );
    }
}
