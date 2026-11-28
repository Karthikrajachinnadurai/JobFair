package com.megajobfair.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Admin adds a candidate by hand (walk-in, or a form problem) with 1 to 5 companies. */
public record StudentCreateRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Email String email,
        @Size(max = 20) String phone,
        @NotNull Long courseId,
        @NotEmpty @Size(max = 5) List<Long> companyIds
) {
}
