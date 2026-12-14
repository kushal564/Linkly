package com.linkly.dto.auth;

public record LogoutRequest(
        String refreshToken
) {
}
