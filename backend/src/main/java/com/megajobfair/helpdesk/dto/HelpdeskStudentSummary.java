package com.megajobfair.helpdesk.dto;

/** One search result. hasAbsentCompany = this candidate needs a replacement. */
public record HelpdeskStudentSummary(
        Long id,
        String name,
        String email,
        String phone,
        String qualification,
        int companies,
        boolean hasAbsentCompany
) {
}
