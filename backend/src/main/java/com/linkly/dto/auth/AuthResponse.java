package com.linkly.dto.auth;

import com.linkly.dto.user.UserDto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserDto user
) {
}
