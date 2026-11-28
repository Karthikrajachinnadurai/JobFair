package com.megajobfair.admin.dto;

import com.megajobfair.domain.enums.Role;

public record UserResponse(Long id, String email, Role role, Long companyId, String companyName) {
}
