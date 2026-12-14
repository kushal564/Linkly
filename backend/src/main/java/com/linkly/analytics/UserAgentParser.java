package com.linkly.analytics;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Locale;

@Component
public class UserAgentParser {

    public ParsedClientInfo parse(String userAgent, String rawReferrer, String countryHeader) {
        String ua = userAgent != null ? userAgent.toLowerCase(Locale.ROOT) : "";

        String deviceType = detectDeviceType(ua);
        String browser = detectBrowser(ua);
        String os = detectOperatingSystem(ua);
        String referrer = normalizeReferrer(rawReferrer);
        String country = normalizeCountry(countryHeader);

        return new ParsedClientInfo(deviceType, browser, os, referrer, country);
    }

    private String detectDeviceType(String ua) {
        if (ua.isEmpty()) {
            return "Unknown";
        }
        if (ua.contains("bot") || ua.contains("crawler") || ua.contains("spider") || ua.contains("curl") || ua.contains("postman")) {
            return "Bot";
        }
        if (ua.contains("ipad") || ua.contains("tablet") || (ua.contains("android") && !ua.contains("mobile"))) {
            return "Tablet";
        }
        if (ua.contains("mobile") || ua.contains("iphone") || ua.contains("ipod") || ua.contains("android")) {
            return "Mobile";
        }
        return "Desktop";
    }

    private String detectBrowser(String ua) {
        if (ua.isEmpty()) {
            return "Unknown";
        }
        if (ua.contains("edg/") || ua.contains("edge/")) {
            return "Edge";
        }
        if (ua.contains("opr/") || ua.contains("opera")) {
            return "Opera";
        }
        if (ua.contains("chrome/") && !ua.contains("chromium")) {
            return "Chrome";
        }
        if (ua.contains("firefox/")) {
            return "Firefox";
        }
        if (ua.contains("safari/") && !ua.contains("chrome")) {
            return "Safari";
        }
        if (ua.contains("curl")) {
            return "cURL";
        }
        if (ua.contains("bot") || ua.contains("crawler") || ua.contains("spider")) {
            return "Bot";
        }
        return "Other";
    }

    private String detectOperatingSystem(String ua) {
        if (ua.isEmpty()) {
            return "Unknown";
        }
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ipod")) {
            return "iOS";
        }
        if (ua.contains("android")) {
            return "Android";
        }
        if (ua.contains("windows")) {
            return "Windows";
        }
        if (ua.contains("mac os x") || ua.contains("macintosh")) {
            return "macOS";
        }
        if (ua.contains("linux") || ua.contains("x11")) {
            return "Linux";
        }
        return "Other";
    }

    private String normalizeReferrer(String rawReferrer) {
        if (rawReferrer == null || rawReferrer.isBlank()) {
            return "Direct";
        }
        try {
            URI uri = new URI(rawReferrer.trim());
            String host = uri.getHost();
            if (host != null && !host.isBlank()) {
                return host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
            }
        } catch (Exception ignored) {
            // Fall through to safe truncation
        }
        String sanitized = rawReferrer.trim().replaceAll("[\\p{Cntrl}]", "");
        if (sanitized.isEmpty()) {
            return "Direct";
        }
        return sanitized.length() > 100 ? sanitized.substring(0, 100) : sanitized;
    }

    private String normalizeCountry(String countryHeader) {
        if (countryHeader == null || countryHeader.isBlank()) {
            return "Unknown";
        }
        String normalized = countryHeader.trim().toUpperCase(Locale.ROOT);
        if ("XX".equals(normalized) || "T1".equals(normalized) || "UNKNOWN".equals(normalized)) {
            return "Unknown";
        }
        return normalized.length() > 100 ? normalized.substring(0, 100) : normalized;
    }

    public record ParsedClientInfo(
            String deviceType,
            String browser,
            String operatingSystem,
            String referrer,
            String country
    ) {
    }
}
