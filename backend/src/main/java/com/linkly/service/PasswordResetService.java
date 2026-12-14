package com.linkly.service;

import com.linkly.config.AppProperties;
import com.linkly.dto.auth.ForgotPasswordRequest;
import com.linkly.dto.auth.ForgotPasswordResponse;
import com.linkly.dto.auth.ResetPasswordRequest;
import com.linkly.entity.PasswordResetToken;
import com.linkly.entity.User;
import com.linkly.exception.BadRequestException;
import com.linkly.repository.PasswordResetTokenRepository;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.UserRepository;
import com.linkly.util.TokenHashUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final String GENERIC_FORGOT_MESSAGE =
            "If an account exists for that email, password reset instructions have been generated.";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Transactional
    public ForgotPasswordResponse requestPasswordReset(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return new ForgotPasswordResponse(GENERIC_FORGOT_MESSAGE, null);
        }

        User user = userOpt.get();
        passwordResetTokenRepository.invalidateAllByUserId(user.getId());

        String rawToken = TokenHashUtils.generateOpaqueToken(32);
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .tokenHash(TokenHashUtils.sha256Hex(rawToken))
                .user(user)
                .expiryDate(Instant.now().plus(
                        appProperties.getAuth().getPasswordResetExpirationMinutes(),
                        ChronoUnit.MINUTES
                ))
                .used(false)
                .build();
        passwordResetTokenRepository.save(resetToken);

        log.info("Password reset requested for user id={}", user.getId());

        String exposedToken = appProperties.getAuth().isExposeResetTokenInResponse() ? rawToken : null;
        return new ForgotPasswordResponse(GENERIC_FORGOT_MESSAGE, exposedToken);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = TokenHashUtils.sha256Hex(request.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token"));

        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BadRequestException("Invalid or expired password reset token");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        // Revoke all refresh tokens after password change
        refreshTokenRepository.revokeAllByUserId(user.getId());
        log.info("Password reset completed for user id={}", user.getId());
    }
}
