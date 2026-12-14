package com.linkly;

import com.linkly.config.AppProperties;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.service.ShortCodeGeneratorService;
import com.linkly.url.UrlValidator;
import com.linkly.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortCodeGeneratorServiceTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Test
    void generatesUniqueBase62CodeAndRetriesOnCollision() {
        AppProperties properties = new AppProperties();
        ShortCodeGeneratorService generator = new ShortCodeGeneratorService(shortUrlRepository, properties, new UrlValidator());

        when(shortUrlRepository.existsByShortCode(anyString()))
                .thenReturn(true, true, false);

        String code = generator.generateUniqueCode();

        assertThat(code).matches("^[0-9A-Za-z]{7}$");
        verify(shortUrlRepository, times(3)).existsByShortCode(anyString());
    }

    @Test
    void urlValidatorRejectsDangerousSchemesAndAcceptsValidUrls() {
        UrlValidator validator = new UrlValidator();

        assertThat(validator.validateAndNormalizeUrl("https://example.com/products/phone?id=1"))
                .isEqualTo("https://example.com/products/phone?id=1");

        assertThatThrownBy(() -> validator.validateAndNormalizeUrl("javascript:alert(1)"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeUrl("file:///etc/passwd"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeUrl("data:text/html,<script>"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateCustomAlias("admin"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateCustomAlias("ab"))
                .isInstanceOf(BadRequestException.class);
    }
}
