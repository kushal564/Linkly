package com.linkly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.linkly.dto.auth.RegisterRequest;
import com.linkly.dto.url.CreateUrlRequest;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.PasswordResetTokenRepository;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublicBaseUrlTest {

    private static String decodeQrPng(byte[] pngBytes) throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Result result = new MultiFormatReader().decode(bitmap);
        return result.getText();
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @ActiveProfiles("test")
    class LocalDefaultBaseUrlTests {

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
                                    new RegisterRequest("Local Tester", "local@linkly.io", "StrongPass123!"))))
                    .andExpect(status().isCreated())
                    .andReturn();
            token = objectMapper.readTree(res.getResponse().getContentAsString())
                    .at("/data/accessToken").asText();
        }

        @Test
        void localEnvironmentUsesLocalhost8080ForShortUrlCustomAliasAndQrCode() throws Exception {
            MvcResult createRes = mockMvc.perform(post("/api/urls")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new CreateUrlRequest("https://example.com/local", "local-alias", null, null, null))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.shortUrl").value("http://localhost:8080/local-alias"))
                    .andReturn();

            String id = objectMapper.readTree(createRes.getResponse().getContentAsString())
                    .at("/data/id").asText();

            byte[] qrPng = mockMvc.perform(get("/api/urls/" + id + "/qr")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsByteArray();

            assertThat(decodeQrPng(qrPng)).isEqualTo("http://localhost:8080/local-alias");

            mockMvc.perform(get("/local-alias"))
                    .andExpect(status().isFound())
                    .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/local"));
        }
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @ActiveProfiles("test")
    @TestPropertySource(properties = {
            "app.public-base-url=${PUBLIC_BASE_URL:http://localhost:8080}",
            "PUBLIC_BASE_URL=https://example.onrender.com/"
    })
    class ProductionEnvOverrideBaseUrlTests {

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
                                    new RegisterRequest("Prod Tester", "prod@linkly.io", "StrongPass123!"))))
                    .andExpect(status().isCreated())
                    .andReturn();
            token = objectMapper.readTree(res.getResponse().getContentAsString())
                    .at("/data/accessToken").asText();
        }

        @Test
        void publicBaseUrlEnvOverridesGeneratedShortUrlCustomAliasQrAndPreservesRedirect() throws Exception {
            // Auto-generated short code
            MvcResult autoRes = mockMvc.perform(post("/api/urls")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new CreateUrlRequest("https://example.com/auto-page", null, null, null, null))))
                    .andExpect(status().isCreated())
                    .andReturn();

            JsonNode autoJson = objectMapper.readTree(autoRes.getResponse().getContentAsString()).at("/data");
            String autoCode = autoJson.get("shortCode").asText();
            assertThat(autoJson.get("shortUrl").asText()).isEqualTo("https://example.onrender.com/" + autoCode);

            // Custom alias
            MvcResult aliasRes = mockMvc.perform(post("/api/urls")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new CreateUrlRequest("https://example.com/custom-page", "render-demo", null, null, null))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.shortUrl").value("https://example.onrender.com/render-demo"))
                    .andReturn();

            String aliasId = objectMapper.readTree(aliasRes.getResponse().getContentAsString())
                    .at("/data/id").asText();

            // QR code encodes the configured public base URL
            byte[] qrPng = mockMvc.perform(get("/api/urls/" + aliasId + "/qr")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsByteArray();

            assertThat(decodeQrPng(qrPng)).isEqualTo("https://example.onrender.com/render-demo");

            // Redirect endpoint still resolves by shortCode
            mockMvc.perform(get("/render-demo"))
                    .andExpect(status().isFound())
                    .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/custom-page"));
        }
    }
}
