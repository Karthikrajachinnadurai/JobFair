package com.megajobfair.shared;

import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.enums.RegistrationStatus;

/** One of a candidate's companies, as shown to the admin and the help desk. */
public record StudentCompanyView(
        Long registrationId,
        Long companyId,
        String companyName,
        boolean companyAbsent,
        RegistrationStatus status
) {
    public static StudentCompanyView of(Registration r) {
        Company c = r.getCompany();
        return new StudentCompanyView(r.getId(), c.getId(), c.getName(), c.isAbsent(), r.getStatus());
    }
}
