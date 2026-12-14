package com.linkly.service;

import com.linkly.config.AppProperties;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.url.UrlValidator;
import com.linkly.util.Base62Encoder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ShortCodeGeneratorService {

    private final ShortUrlRepository shortUrlRepository;
    private final AppProperties appProperties;
    private final UrlValidator urlValidator;

    public String generateUniqueCode() {
        int length = appProperties.getShortCode().getDefaultLength();
        int maxRetries = appProperties.getShortCode().getMaxRetries();

        for (int attempt = 0; attempt < maxRetries; attempt++) {
            String candidate = attempt < maxRetries - 1
                    ? Base62Encoder.randomCode(length)
                    : deriveFromUuid(length + 1);
            if (!urlValidator.isReservedCode(candidate) && !shortUrlRepository.existsByShortCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique short code after " + maxRetries + " attempts");
    }

    private String deriveFromUuid(int targetLength) {
        UUID uuid = UUID.randomUUID();
        long raw = ByteBuffer.wrap(new byte[8])
                .putLong(uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits())
                .getLong(0);
        long positive = raw & Long.MAX_VALUE;
        String encoded = Base62Encoder.encode(positive);
        if (encoded.length() >= targetLength) {
            return encoded.substring(0, targetLength);
        }
        return encoded + Base62Encoder.randomCode(targetLength - encoded.length());
    }
}
