package com.megajobfair.admin.dto;

import java.time.Instant;

public record StudentSummary(Long id, String name, String email, String phone, String qualification, Instant registeredAt) {
}
