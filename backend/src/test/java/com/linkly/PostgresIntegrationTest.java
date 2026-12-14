package com.linkly;

import com.linkly.entity.Role;
import com.linkly.entity.ShortUrl;
import com.linkly.entity.User;
import com.linkly.repository.ClickEventRepository;
import com.linkly.repository.PasswordResetTokenRepository;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.ShortUrlRepository;
import com.linkly.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.password=testcontainers",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "app.cache.enabled=false",
        "app.analytics.visitor-salt=test-visitor-salt-only",
        "app.jwt.secret=dGVzdC1qd3Qtc2VjcmV0LWtleS10aGF0LWlzLWF0LWxlYXN0LTY0LWJ5dGVzLWxvbmctZm9yLWhzMjU2LXNpZ25pbmc="
})
class PostgresIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private ClickEventRepository clickEventRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        clickEventRepository.deleteAll();
        shortUrlRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void flywayMigrationsAndJpaValidateSucceedAgainstRealPostgres() {
        User user = userRepository.save(User.builder()
                .name("PG Integration")
                .email("pg-test@linkly.io")
                .password("$2a$12$dummyhashedpasswordvalue000000000000000000000000000000")
                .role(Role.USER)
                .build());

        ShortUrl shortUrl = shortUrlRepository.save(ShortUrl.builder()
                .originalUrl("https://postgresql.org")
                .shortCode("pg-home")
                .user(user)
                .active(true)
                .build());

        assertThat(shortUrlRepository.findByShortCode("pg-home")).isPresent();
        assertThat(shortUrl.getId()).isNotNull();
    }
}
