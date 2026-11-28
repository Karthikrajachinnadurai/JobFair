package com.megajobfair.company.dto;

import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.entity.Student;
import com.megajobfair.domain.enums.RegistrationStatus;

import java.time.Instant;
import java.util.List;

/** One candidate in the company portal list. allowedNext = the status buttons to show. */
public record CompanyStudentRow(
        Long registrationId,
        Long studentId,
        String name,
        String email,
        String phone,
        String qualification,
        RegistrationStatus status,
        List<RegistrationStatus> allowedNext,
        Instant registeredAt
) {
    public static CompanyStudentRow of(Registration r) {
        Student s = r.getStudent();
        return new CompanyStudentRow(r.getId(), s.getId(), s.getName(), s.getEmail(), s.getPhone(),
                s.getCourse().getName(), r.getStatus(), List.copyOf(r.getStatus().allowedNext()), s.getCreatedAt());
    }
}
