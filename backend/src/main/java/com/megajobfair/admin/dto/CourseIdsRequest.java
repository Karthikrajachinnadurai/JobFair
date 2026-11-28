package com.megajobfair.admin.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Body: { "courseIds": [1, 3, 5] } */
public record CourseIdsRequest(@NotNull List<Long> courseIds) {
}
