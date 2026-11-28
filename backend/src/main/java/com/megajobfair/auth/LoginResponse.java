package com.megajobfair.auth;

import com.megajobfair.domain.enums.Role;

import java.time.Instant;

/** The frontend stores the token and opens the portal that matches the role. */
public record LoginResponse(
        String token,
        Instant expiresAt,
        Long userId,
        String email,
        Role role,
        Long companyId,
        String companyName
) {
}
