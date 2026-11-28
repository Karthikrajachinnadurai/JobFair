package com.megajobfair.admin.dto;

import com.megajobfair.domain.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A login. companyId is required for COMPANY and must be empty for ADMIN / HELPDESK. */
public record UserCreateRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotNull Role role,
        Long companyId
) {
}
