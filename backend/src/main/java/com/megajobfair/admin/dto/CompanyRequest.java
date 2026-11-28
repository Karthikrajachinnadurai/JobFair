package com.megajobfair.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Create or edit a company: its name and the qualifications it accepts. */
public record CompanyRequest(
        @NotBlank @Size(max = 150) String name,
        List<Long> courseIds
) {
}
