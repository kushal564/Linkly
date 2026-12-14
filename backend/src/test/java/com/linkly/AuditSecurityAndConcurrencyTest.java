package com.linkly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkly.analytics.UserAgentParser;
import com.linkly.config.AppProperties;
import com.linkly.dto.auth.ForgotPasswordRequest;
import com.linkly.dto.auth.RegisterRequest;
import com.linkly.dto.auth.ResetPasswordRequest;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.dto.url.UpdateUrlRequest;
import com.linkly.dto.url.UrlResponse;
import com.linkly.entity.PasswordResetToken;
import com.linkly.entity.Role;
import com.linkly.entity.ShortUrl;
import com.linkly.entity.User;
import com.linkly.exception.BadRequestException;
import com.linkly.redirect.CachedUrlEntry;
import com.linkly.repository.*;
import com.linkly.security.RateLimitingFilter;
import com.linkly.service.CacheService;
import com.linkly.service.RedirectService;
import com.linkly.service.ShortCodeGeneratorService;
import com.linkly.service.UrlService;
import com.linkly.url.UrlValidator;
import com.linkly.util.IpUtils;
import com.linkly.util.TokenHashUtils;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditSecurityAndConcurrencyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private ClickEventRepository clickEventRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private UrlService urlService;

    @Autowired
    private UrlValidator urlValidator;

    @Autowired
    private UserAgentParser userAgentParser;

    @MockitoSpyBean
    private ShortCodeGeneratorService shortCodeGeneratorService;

    @MockitoSpyBean
    private CacheService cacheService;

    @MockitoSpyBean
    private ShortUrlRepository spyShortUrlRepository;

    @Autowired
    private RedirectService redirectService;

    @BeforeEach
    void setUp() {
        clickEventRepository.deleteAll();
        shortUrlRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void rejectsExpiredAndTamperedJwtTokens() throws Exception {
        var key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(appProperties.getJwt().getSecret()));
        String expiredToken = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .issuer(appProperties.getJwt().getIssuer())
                .claim("email", "expired@linkly.io")
                .issuedAt(Date.from(Instant.now().minus(2, ChronoUnit.HOURS)))
                .expiration(Date.from(Instant.now().minus(1, ChronoUnit.HOURS)))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + expiredToken + "tampered"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsExpiredAndReusedPasswordResetTokens() throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Reset Tester", "reset-audit@linkly.io", "StrongPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID userId = UUID.fromString(objectMapper.readTree(regRes.getResponse().getContentAsString())
                .at("/data/user/id").asText());
        User user = userRepository.findById(userId).orElseThrow();

        // Expired token cannot be used
        String expiredRaw = "expired-raw-token";
        passwordResetTokenRepository.save(PasswordResetToken.builder()
                .tokenHash(TokenHashUtils.sha256Hex(expiredRaw))
                .user(user)
                .expiryDate(Instant.now().minus(5, ChronoUnit.MINUTES))
                .used(false)
                .build());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(expiredRaw, "NewPass123!"))))
                .andExpect(status().isBadRequest());

        // Valid token works once and cannot be reused
        MvcResult forgotRes = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("reset-audit@linkly.io"))))
                .andExpect(status().isOk())
                .andReturn();
        String validToken = objectMapper.readTree(forgotRes.getResponse().getContentAsString())
                .at("/data/resetToken").asText();

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(validToken, "NewPass123!"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(validToken, "AnotherPass123!"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blocksPhishingUserInfoAndOpenRedirectUrlsAndRespectsProxyHeaderSetting() {
        assertThatThrownBy(() -> urlValidator.validateAndNormalizeUrl("https://google.com@evil.example.com/phish"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidator.validateAndNormalizeUrl("//evil.example.com"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidator.validateCustomAlias("assets"))
                .isInstanceOf(BadRequestException.class);
        assertThat(urlValidator.isReservedCode("PROFILE")).isTrue();

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("198.51.100.5");
        req.addHeader("X-Forwarded-For", "203.0.113.99");

        assertThat(IpUtils.extractClientIp(req, false)).isEqualTo("198.51.100.5");
        assertThat(IpUtils.extractClientIp(req, true)).isEqualTo("203.0.113.99");
    }

    @Test
    void rateLimiterReturns429WhenLimitExceeded() throws Exception {
        AppProperties props = new AppProperties();
        props.getRateLimit().setEnabled(true);
        props.getRateLimit().setAuthRequestsPerMinute(2);
        RateLimitingFilter filter = new RateLimitingFilter(props, objectMapper);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertThat(res.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/auth/login");
        blockedReq.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, new MockFilterChain());
        assertThat(blockedRes.getStatus()).isEqualTo(429);
    }

    @Test
    void recoversFromDatabaseUniqueConstraintCollisionAndSupportsConcurrentCreations() throws Exception {
        User owner = userRepository.save(User.builder()
                .name("Concurrent User")
                .email("concurrent@linkly.io")
                .password("hashed")
                .role(Role.USER)
                .build());

        shortUrlRepository.save(ShortUrl.builder()
                .originalUrl("https://existing.example.com")
                .shortCode("collide1")
                .user(owner)
                .active(true)
                .build());

        // Simulate generator returning an already-persisted code before a fresh code
        doReturn("collide1", "fresh99")
                .when(shortCodeGeneratorService)
                .generateUniqueCode();

        UrlResponse created = urlService.createUrl(
                owner.getId(),
                new CreateUrlRequest("https://target.example.com", null, "Title", null, null)
        );
        assertThat(created.shortCode()).isEqualTo("fresh99");
        assertThat(created.userId()).isEqualTo(owner.getId());

        // Concurrent creations produce distinct codes
        reset(shortCodeGeneratorService);
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Callable<UrlResponse>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int idx = i;
            tasks.add(() -> urlService.createUrl(
                    owner.getId(),
                    new CreateUrlRequest("https://example.com/item/" + idx, null, null, null, null)
            ));
        }

        List<Future<UrlResponse>> futures = pool.invokeAll(tasks);
        pool.shutdown();
        Set<String> codes = new HashSet<>();
        for (Future<UrlResponse> future : futures) {
            codes.add(future.get().shortCode());
        }
        assertThat(codes).hasSize(threads);
    }

    @Test
    void redirectUsesCacheHitWithoutDatabaseLookupAndEvictsOnUpdateDelete() {
        User owner = userRepository.save(User.builder()
                .name("Cache User")
                .email("cache@linkly.io")
                .password("hashed")
                .role(Role.USER)
                .build());

        UrlResponse created = urlService.createUrl(
                owner.getId(),
                new CreateUrlRequest("https://cache-target.example.com", "cached1", null, null, null)
        );

        doReturn(Optional.of(new CachedUrlEntry(created.id(), "https://cache-target.example.com", null)))
                .when(cacheService)
                .getCachedUrl("cached1");

        clearInvocations(spyShortUrlRepository);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/cached1");
        String target = redirectService.resolveRedirectTarget("cached1", req);

        assertThat(target).isEqualTo("https://cache-target.example.com");
        verify(spyShortUrlRepository, never()).findByShortCode("cached1");

        urlService.updateUrl(owner.getId(), created.id(),
                new UpdateUrlRequest("https://updated-target.example.com", null, null, null, false, null));
        verify(cacheService, atLeastOnce()).evictUrl("cached1");

        urlService.deleteUrl(owner.getId(), created.id());
        verify(cacheService, atLeast(2)).evictUrl("cached1");
    }

    @Test
    void sanitizesMalformedUserAgentAndReferrerValues() {
        var parsedNull = userAgentParser.parse(null, null, null);
        assertThat(parsedNull.deviceType()).isEqualTo("Unknown");
        assertThat(parsedNull.browser()).isEqualTo("Unknown");
        assertThat(parsedNull.operatingSystem()).isEqualTo("Unknown");
        assertThat(parsedNull.referrer()).isEqualTo("Direct");
        assertThat(parsedNull.country()).isEqualTo("Unknown");

        String longMalformedRef = "not a valid uri \r\n\t" + "x".repeat(150);
        var parsedMalformed = userAgentParser.parse("CustomWeirdAgent/1.0", longMalformedRef, "XX");
        assertThat(parsedMalformed.referrer()).hasSize(100);
        assertThat(parsedMalformed.referrer()).doesNotContain("\r", "\n");
        assertThat(parsedMalformed.country()).isEqualTo("Unknown");
    }
}
