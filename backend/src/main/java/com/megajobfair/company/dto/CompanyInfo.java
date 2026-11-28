package com.megajobfair.company.dto;

import java.util.List;

/** Header of the company portal: the company and its counts. */
public record CompanyInfo(
        Long id,
        String name,
        boolean absent,
        List<String> qualifications,
        long total,
        long pending,
        long shortlisted,
        long selected,
        long rejected
) {
}
