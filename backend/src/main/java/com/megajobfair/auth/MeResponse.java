package com.megajobfair.auth;

import com.megajobfair.domain.enums.Role;

public record MeResponse(Long userId, String email, Role role, Long companyId, String companyName) {
}
