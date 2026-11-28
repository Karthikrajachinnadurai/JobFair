package com.megajobfair.security;

import com.megajobfair.domain.enums.Role;

/**
 * The logged-in user, rebuilt from the JWT on every request.
 * Controllers receive it with @AuthenticationPrincipal AuthUser user.
 * companyId is only set for COMPANY logins.
 */
public record AuthUser(Long id, String email, Role role, Long companyId) {
}
