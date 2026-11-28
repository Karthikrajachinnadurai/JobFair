package com.megajobfair.domain.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * A student's status at one company.
 * PENDING -> SHORTLISTED -> SELECTED / REJECTED, and PENDING may also go straight to SELECTED / REJECTED.
 * SELECTED and REJECTED are final for the company login; only the admin can correct them.
 */
public enum RegistrationStatus {
    PENDING,
    SHORTLISTED,
    SELECTED,
    REJECTED;

    public Set<RegistrationStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(SHORTLISTED, SELECTED, REJECTED);
            case SHORTLISTED -> EnumSet.of(SELECTED, REJECTED);
            case SELECTED, REJECTED -> EnumSet.noneOf(RegistrationStatus.class);
        };
    }

    public boolean canMoveTo(RegistrationStatus next) {
        return allowedNext().contains(next);
    }
}
