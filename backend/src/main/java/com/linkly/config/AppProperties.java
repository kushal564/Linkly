package com.linkly.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String publicBaseUrl = "http://localhost:8080";
    private String frontendUrl = "http://localhost:5173";
    private List<String> corsAllowedOrigins = new ArrayList<>(List.of("http://localhost:5173", "http://localhost:3000"));
    private Jwt jwt = new Jwt();
    private Cache cache = new Cache();
    private ShortCode shortCode = new ShortCode();
    private RateLimit rateLimit = new RateLimit();
    private Analytics analytics = new Analytics();
    private Auth auth = new Auth();
    private Security security = new Security();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long accessTokenExpirationMs = 900_000L; // 15 minutes
        private long refreshTokenExpirationMs = 604_800_000L; // 7 days
        private String issuer = "linkly";
    }

    @Getter
    @Setter
    public static class Cache {
        private long defaultTtlSeconds = 3600L;
        private boolean enabled = true;
    }

    @Getter
    @Setter
    public static class ShortCode {
        private int defaultLength = 7;
        private int maxRetries = 8;
    }

    @Getter
    @Setter
    public static class RateLimit {
        private boolean enabled = true;
        private int authRequestsPerMinute = 20;
        private int urlCreateRequestsPerMinute = 30;
        private int publicShortenRequestsPerMinute = 10;
    }

    @Getter
    @Setter
    public static class Analytics {
        private String visitorSalt;
    }

    @Getter
    @Setter
    public static class Auth {
        private long passwordResetExpirationMinutes = 30L;
        private boolean exposeResetTokenInResponse = false;
    }

    @Getter
    @Setter
    public static class Security {
        private boolean trustProxyHeaders = false;
    }
}
