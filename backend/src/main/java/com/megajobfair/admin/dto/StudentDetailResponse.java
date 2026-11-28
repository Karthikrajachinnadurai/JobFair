package com.megajobfair.admin.dto;

import com.megajobfair.shared.ChangeView;
import com.megajobfair.shared.StudentCompanyView;

import java.time.Instant;
import java.util.List;

/** One candidate with their companies and the help desk replacements. */
public record StudentDetailResponse(
        Long id,
        String name,
        String email,
        String phone,
        Long courseId,
        String qualification,
        Instant registeredAt,
        List<StudentCompanyView> companies,
        List<ChangeView> changes
) {
}
