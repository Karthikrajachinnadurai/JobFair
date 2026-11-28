package com.megajobfair.admin.dto;

import com.megajobfair.shared.CourseRef;

import java.util.List;

public record CompanyResponse(
        Long id,
        String name,
        boolean absent,
        List<CourseRef> courses,
        long students,
        List<String> logins
) {
}
