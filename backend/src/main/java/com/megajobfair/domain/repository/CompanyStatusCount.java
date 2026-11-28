package com.megajobfair.domain.repository;

import com.megajobfair.domain.enums.RegistrationStatus;

/** How many registrations one company has in one status. */
public record CompanyStatusCount(Long companyId, RegistrationStatus status, long count) {
}
