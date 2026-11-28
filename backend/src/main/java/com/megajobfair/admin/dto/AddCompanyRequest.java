package com.megajobfair.admin.dto;

import jakarta.validation.constraints.NotNull;

/** Admin adds one company to a candidate. */
public record AddCompanyRequest(@NotNull Long companyId) {
}
