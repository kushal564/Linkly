package com.linkly.url;

import com.linkly.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class UrlValidator {

    private static final int MAX_URL_LENGTH = 2048;
    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{3,32}$");
    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");
    private static final Set<String> RESERVED_CODES = Set.of(
            "api", "login", "register", "forgot-password", "reset-password",
            "dashboard", "links", "admin", "settings", "profile",
            "swagger-ui", "v3", "actuator", "error", "favicon.ico", "health", "qr", "public",
            "assets", "static", "robots.txt", "sitemap.xml"
    );

    public String validateAndNormalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException("Original URL is required");
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() > MAX_URL_LENGTH) {
            throw new BadRequestException("URL exceeds maximum allowed length of " + MAX_URL_LENGTH + " characters");
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new BadRequestException("Invalid URL format");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_SCHEMES.contains(scheme)) {
            throw new BadRequestException("Only http and https URLs are allowed");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException("URL must contain a valid host");
        }

        if (uri.getRawUserInfo() != null) {
            throw new BadRequestException("URLs containing embedded credentials are not allowed");
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        if ("169.254.169.254".equals(lowerHost) || "metadata.google.internal".equals(lowerHost)) {
            throw new BadRequestException("Target host is not permitted");
        }

        return uri.toString();
    }

    public String validateCustomAlias(String alias) {
        if (alias == null || alias.isBlank()) {
            return null;
        }
        String trimmed = alias.trim();
        if (!ALIAS_PATTERN.matcher(trimmed).matches()) {
            throw new BadRequestException(
                    "Custom alias must be 3-32 characters and contain only letters, numbers, hyphens, or underscores"
            );
        }
        if (isReservedCode(trimmed)) {
            throw new BadRequestException("This alias is reserved and cannot be used");
        }
        return trimmed;
    }

    public boolean isReservedCode(String code) {
        return code != null && RESERVED_CODES.contains(code.trim().toLowerCase(Locale.ROOT));
    }
}
