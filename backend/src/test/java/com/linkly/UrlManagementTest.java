package com.linkly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.linkly.dto.auth.RegisterRequest;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.dto.url.UpdateUrlRequest;
import com.linkly.dto.url.UpdateUrlStatusRequest;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UrlManagementTest {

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

    private String ownerToken;
    private String otherUserToken;

    @BeforeEach
    void setUp() throws Exception {
        clickEventRepository.deleteAll();
        shortUrlRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        ownerToken = registerAndGetToken("Owner User", "owner@linkly.io");
        otherUserToken = registerAndGetToken("Other User", "other@linkly.io");
    }

    private String registerAndGetToken(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(name, email, "StrongPass123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.at("/data/accessToken").asText();
    }

    @Test
    void createSearchUpdateToggleDeleteAndPreventIdor() throws Exception {
        CreateUrlRequest create = new CreateUrlRequest(
                "https://example.com/products/electronics/mobile/samsung-galaxy",
                "galaxy-s25",
                "Samsung Galaxy Page",
                "Promo link",
                Instant.now().plus(7, ChronoUnit.DAYS)
        );

        MvcResult createRes = mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.shortCode").value("galaxy-s25"))
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn();

        String urlId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        // Duplicate custom alias returns 409 Conflict
        mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + otherUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isConflict());

        // Malicious URL scheme rejected
        mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("javascript:alert(1)", null, null, null, null))))
                .andExpect(status().isBadRequest());

        // IDOR check: another user cannot read, edit, or delete owner's link
        mockMvc.perform(get("/api/urls/" + urlId)
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/urls/" + urlId)
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isForbidden());

        // Search and filter works for owner
        mockMvc.perform(get("/api/urls")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("search", "galaxy")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        // Update metadata works
        mockMvc.perform(put("/api/urls/" + urlId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateUrlRequest(null, "Updated Title", "Updated desc", null, false, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Title"));

        // Deactivate link
        mockMvc.perform(patch("/api/urls/" + urlId + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlStatusRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        // Delete link
        mockMvc.perform(delete("/api/urls/" + urlId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/urls/" + urlId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound());
    }
}
