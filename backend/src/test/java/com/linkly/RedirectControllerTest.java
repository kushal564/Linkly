package com.linkly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkly.dto.auth.RegisterRequest;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.dto.url.UpdateUrlStatusRequest;
import com.linkly.entity.ShortUrl;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.PasswordResetTokenRepository;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.repository.UserRepository;
import com.linkly.service.CacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RedirectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClickEventRepository clickEventRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoSpyBean
    private CacheService cacheService;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        clickEventRepository.deleteAll();
        shortUrlRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Redirect Tester", "redirect@linkly.io", "StrongPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        token = json.at("/data/accessToken").asText();
    }

    @Test
    void redirectsValidShortCodeAndReturnsErrorsForInvalidDisabledExpired() throws Exception {
        CreateUrlRequest create = new CreateUrlRequest(
                "https://spring.io/projects/spring-boot",
                "spring-boot",
                "Spring Boot",
                null,
                null
        );

        MvcResult createdRes = mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andReturn();

        String urlId = objectMapper.readTree(createdRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        // Valid link redirects 302
        mockMvc.perform(get("/spring-boot")
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0.0.0")
                        .header("Referer", "https://github.com/linkly"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://spring.io/projects/spring-boot"));

        verify(cacheService, atLeastOnce()).getCachedUrl("spring-boot");
        verify(cacheService, atLeastOnce()).cacheUrl(any(ShortUrl.class));

        // Unknown short code -> 404 HTML for browser
        mockMvc.perform(get("/nonexistent99")
                        .header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));

        // Disabled link -> 410 Gone
        mockMvc.perform(patch("/api/urls/" + urlId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlStatusRequest(false))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/spring-boot")
                        .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isGone());

        // Expired link -> 410 Gone
        ShortUrl expired = ShortUrl.builder()
                .originalUrl("https://example.com/old")
                .shortCode("expired-link")
                .active(true)
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build();
        shortUrlRepository.save(expired);

        mockMvc.perform(get("/expired-link")
                        .header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE))
                .andExpect(status().isGone())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }
}
