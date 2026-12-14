package com.linkly.security;

import com.linkly.entity.Role;
import com.linkly.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UserPrincipal> getCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public static UserPrincipal requireCurrentPrincipal() {
        return getCurrentPrincipal()
                .orElseThrow(() -> new UnauthorizedException("Authentication is required"));
    }

    public static UUID requireCurrentUserId() {
        return requireCurrentPrincipal().getId();
    }

    public static boolean isAdmin() {
        return getCurrentPrincipal()
                .map(p -> p.getRole() == Role.ADMIN)
                .orElse(false);
    }
}
