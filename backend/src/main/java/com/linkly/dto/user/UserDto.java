package com.linkly.dto.user;

import com.linkly.entity.Role;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
        UUID id,
        String name,
        String email,
        Role role,
        Instant createdAt,
        Instant updatedAt
) {
}
