package com.megajobfair.admin.dto;

import com.megajobfair.domain.repository.NamedCount;

import java.util.List;

/** Admin live view. Every number is counted from the tables. */
public record DashboardResponse(
        long students,
        long presentStudents,
        long registrations,
        long companies,
        long presentCompanies,
        long absentCompanies,
        long pending,
        long shortlisted,
        long selected,
        long rejected,
        List<CompanyStats> perCompany,
        List<NamedCount> perQualification
) {
    public record CompanyStats(
            Long companyId,
            String name,
            boolean absent,
            long total,
            long pending,
            long shortlisted,
            long selected,
            long rejected
    ) {
    }
}
