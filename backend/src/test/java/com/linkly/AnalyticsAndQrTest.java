package com.linkly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkly.dto.auth.RegisterRequest;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.PasswordResetTokenRepository;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsAndQrTest {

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
                                new RegisterRequest("Analytics User", "analytics@linkly.io", "StrongPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        token = json.at("/data/accessToken").asText();
    }

    @Test
    void tracksClicksDevicesReferrersAndGeneratesQrPng() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("https://docs.spring.io", "spring-docs", "Spring Docs", null, null))))
                .andExpect(status().isCreated())
                .andReturn();

        String urlId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        // Simulate 2 clicks from different devices/user-agents
        mockMvc.perform(get("/spring-docs")
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0.0.0")
                        .header("Referer", "https://news.ycombinator.com/item?id=1")
                        .header("X-Forwarded-For", "203.0.113.10"))
                .andExpect(status().isFound());

        mockMvc.perform(get("/spring-docs")
                        .header("User-Agent", "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) Safari/604.1")
                        .header("X-Forwarded-For", "203.0.113.11"))
                .andExpect(status().isFound());

        // Overview analytics
        mockMvc.perform(get("/api/analytics/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalLinks").value(1))
                .andExpect(jsonPath("$.data.totalClicks").value(2))
                .andExpect(jsonPath("$.data.uniqueVisitors").value(2))
                .andExpect(jsonPath("$.data.activeLinks").value(1));

        // Link analytics & timeline
        mockMvc.perform(get("/api/analytics/urls/" + urlId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalClicks").value(2))
                .andExpect(jsonPath("$.data.uniqueVisitors").value(2))
                .andExpect(jsonPath("$.data.deviceDistribution").isArray())
                .andExpect(jsonPath("$.data.browserDistribution").isArray())
                .andExpect(jsonPath("$.data.referrerDistribution").isArray());

        mockMvc.perform(get("/api/analytics/urls/" + urlId + "/timeline")
                        .header("Authorization", "Bearer " + token)
                        .param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(7));

        // QR Code PNG generation
        MvcResult qrResult = mockMvc.perform(get("/api/urls/" + urlId + "/qr")
                        .header("Authorization", "Bearer " + token)
                        .param("download", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"linkly-spring-docs.png\""))
                .andReturn();

        byte[] png = qrResult.getResponse().getContentAsByteArray();
        assertThat(png.length).isGreaterThan(100);
        // PNG magic header: 89 50 4E 47
        assertThat(png[0]).isEqualTo((byte) 0x89);
        assertThat(png[1]).isEqualTo((byte) 0x50);
    }
}
