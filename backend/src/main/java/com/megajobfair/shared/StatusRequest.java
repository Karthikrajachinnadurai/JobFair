package com.megajobfair.shared;

import com.megajobfair.domain.enums.RegistrationStatus;
import jakarta.validation.constraints.NotNull;

/** Body: { "status": "SHORTLISTED" } */
public record StatusRequest(@NotNull RegistrationStatus status) {
}
