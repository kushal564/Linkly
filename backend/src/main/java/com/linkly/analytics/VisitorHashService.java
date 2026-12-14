package com.linkly.analytics;

import com.linkly.config.AppProperties;
import com.linkly.util.TokenHashUtils;
import org.springframework.stereotype.Component;

@Component
public class VisitorHashService {

    private final AppProperties appProperties;

    public VisitorHashService(AppProperties appProperties) {
        String salt = appProperties.getAnalytics().getVisitorSalt();
        if (salt == null || salt.isBlank()) {
            throw new IllegalStateException("VISITOR_HASH_SALT must be configured");
        }
        this.appProperties = appProperties;
    }

    public String computeVisitorHash(String clientIp, String userAgent) {
        String ip = clientIp != null ? clientIp : "unknown";
        String ua = userAgent != null ? userAgent : "";
        String salt = appProperties.getAnalytics().getVisitorSalt();
        return TokenHashUtils.sha256Hex(ip + "|" + ua + "|" + salt);
    }
}
