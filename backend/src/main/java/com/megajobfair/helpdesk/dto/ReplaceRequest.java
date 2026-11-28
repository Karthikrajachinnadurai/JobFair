package com.megajobfair.helpdesk.dto;

import jakarta.validation.constraints.NotNull;

/** Body: { "removeCompanyId": 3, "addCompanyId": 11 } */
public record ReplaceRequest(@NotNull Long removeCompanyId, @NotNull Long addCompanyId) {
}
