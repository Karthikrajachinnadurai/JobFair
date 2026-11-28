package com.megajobfair.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The name must match the Google Form's "Highest Qualification" option exactly. */
public record CourseRequest(@NotBlank @Size(max = 50) String name) {
}
