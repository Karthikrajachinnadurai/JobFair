package com.megajobfair.helpdesk.dto;

import com.megajobfair.shared.ChangeView;
import com.megajobfair.shared.StudentCompanyView;

import java.util.List;

/** A candidate with their companies (absent ones flagged) and earlier replacements. */
public record HelpdeskStudentDetail(
        Long id,
        String name,
        String email,
        String phone,
        Long courseId,
        String qualification,
        List<StudentCompanyView> companies,
        List<ChangeView> changes
) {
}
