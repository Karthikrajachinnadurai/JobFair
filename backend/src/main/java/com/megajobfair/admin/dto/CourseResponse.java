package com.megajobfair.admin.dto;

import com.megajobfair.shared.CourseRef;

import java.util.List;

public record CourseResponse(Long id, String name, long students, List<CourseRef> companies) {
}
