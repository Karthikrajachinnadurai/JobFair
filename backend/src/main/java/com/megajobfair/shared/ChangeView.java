package com.megajobfair.shared;

import com.megajobfair.domain.entity.RegistrationChange;

import java.time.Instant;

/** One help desk replacement, for the change log. */
public record ChangeView(
        Long id,
        Long studentId,
        String studentName,
        String studentEmail,
        Long removedCompanyId,
        String removedCompany,
        Long addedCompanyId,
        String addedCompany,
        String changedBy,
        Instant changedAt
) {
    public static ChangeView of(RegistrationChange c) {
        return new ChangeView(c.getId(),
                c.getStudent().getId(), c.getStudent().getName(), c.getStudent().getEmail(),
                c.getRemovedCompany().getId(), c.getRemovedCompany().getName(),
                c.getAddedCompany().getId(), c.getAddedCompany().getName(),
                c.getChangedBy().getEmail(), c.getChangedAt());
    }
}
