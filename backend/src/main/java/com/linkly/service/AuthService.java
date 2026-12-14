package com.linkly.service;

import com.linkly.config.AppProperties;
import com.linkly.dto.auth.*;
import com.linkly.entity.RefreshToken;
import com.linkly.entity.Role;
import com.linkly.entity.User;
import com.linkly.exception.ConflictException;
import com.linkly.exception.UnauthorizedException;
import com.linkly.mapper.UserMapper;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.UserRepository;
import com.linkly.security.JwtService;
import com.linkly.security.SecurityUtils;
import com.linkly.util.TokenHashUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final AppProperties appProperties;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        User savedUser = userRepository.save(user);
        log.info("Registered new user id={}", savedUser.getId());
        return issueTokens(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        log.info("User logged in id={}", user.getId());
        return issueTokens(user);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = TokenHashUtils.sha256Hex(request.refreshToken().trim());
        RefreshToken existingToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        User user = existingToken.getUser();

        if (existingToken.isRevoked()) {
            // Token reuse detected: revoke all active refresh tokens for this user
            log.warn("Revoked refresh token reuse detected for user id={}", user.getId());
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw new UnauthorizedException("Refresh token has been revoked. Please log in again.");
        }

        if (existingToken.isExpired()) {
            existingToken.setRevoked(true);
            refreshTokenRepository.save(existingToken);
            throw new UnauthorizedException("Refresh token has expired. Please log in again.");
        }

        existingToken.setRevoked(true);
        refreshTokenRepository.save(existingToken);

        return issueTokens(user);
    }

    @Transactional
    public void logout(LogoutRequest request) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String tokenHash = TokenHashUtils.sha256Hex(request.refreshToken().trim());
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
            return;
        }

        SecurityUtils.getCurrentPrincipal().ifPresent(principal ->
                refreshTokenRepository.revokeAllByUserId(principal.getId())
        );
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = TokenHashUtils.generateOpaqueToken(48);

        RefreshToken refreshToken = RefreshToken.builder()
                .tokenHash(TokenHashUtils.sha256Hex(rawRefreshToken))
                .user(user)
                .expiryDate(Instant.now().plusMillis(appProperties.getJwt().getRefreshTokenExpirationMs()))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        long expiresInSeconds = appProperties.getJwt().getAccessTokenExpirationMs() / 1000L;
        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                expiresInSeconds,
                userMapper.toDto(user)
        );
    }
}
