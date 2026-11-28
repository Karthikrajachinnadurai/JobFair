package com.megajobfair.company;

import com.megajobfair.common.ApiException;
import com.megajobfair.common.Text;
import com.megajobfair.company.dto.CompanyInfo;
import com.megajobfair.company.dto.CompanyStudentRow;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Course;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.enums.RegistrationStatus;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.CompanyStatusCount;
import com.megajobfair.domain.repository.RegistrationRepository;
import com.megajobfair.security.AuthUser;
import com.megajobfair.shared.StatusRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Company portal. A company only ever sees and changes ITS OWN students: the company id always
 * comes from the login token, never from the URL or the request body.
 */
@Service
public class CompanyPortalService {

    private final CompanyRepository companyRepository;
    private final RegistrationRepository registrationRepository;

    public CompanyPortalService(CompanyRepository companyRepository, RegistrationRepository registrationRepository) {
        this.companyRepository = companyRepository;
        this.registrationRepository = registrationRepository;
    }

    @Transactional(readOnly = true)
    public CompanyInfo me(AuthUser user) {
        Long companyId = requireCompany(user);
        Company c = companyRepository.findWithCoursesById(companyId)
                .orElseThrow(() -> ApiException.notFound("Company not found"));
        Map<RegistrationStatus, Long> counts = new EnumMap<>(RegistrationStatus.class);
        for (CompanyStatusCount row : registrationRepository.countPerStatusForCompany(companyId)) {
            counts.put(row.status(), row.count());
        }
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        List<String> quals = c.getCourses().stream()
                .sorted(Comparator.comparing(Course::getId)).map(Course::getName).toList();
        return new CompanyInfo(c.getId(), c.getName(), c.isAbsent(), quals, total,
                counts.getOrDefault(RegistrationStatus.PENDING, 0L),
                counts.getOrDefault(RegistrationStatus.SHORTLISTED, 0L),
                counts.getOrDefault(RegistrationStatus.SELECTED, 0L),
                counts.getOrDefault(RegistrationStatus.REJECTED, 0L));
    }

    /** The company's students, optionally filtered by status and by name/email. */
    @Transactional(readOnly = true)
    public List<CompanyStudentRow> students(AuthUser user, RegistrationStatus status, String search) {
        Long companyId = requireCompany(user);
        Set<RegistrationStatus> statuses = status == null
                ? EnumSet.allOf(RegistrationStatus.class)
                : EnumSet.of(status);
        return registrationRepository.findForCompany(companyId, statuses, Text.likePattern(search)).stream()
                .map(CompanyStudentRow::of)
                .toList();
    }

    /**
     * PENDING -> SHORTLISTED -> SELECTED / REJECTED (PENDING may also go straight to SELECTED / REJECTED).
     * SELECTED and REJECTED are final here; only the admin can correct them.
     */
    @Transactional
    public CompanyStudentRow changeStatus(AuthUser user, Long registrationId, StatusRequest request) {
        Long companyId = requireCompany(user);
        Registration r = registrationRepository.findWithStudentAndCompanyById(registrationId)
                .orElseThrow(() -> ApiException.notFound("Registration not found"));
        // Same answer as "not found" so a company cannot probe other companies' registration ids
        if (!r.getCompany().getId().equals(companyId)) {
            throw ApiException.notFound("Registration not found");
        }
        RegistrationStatus current = r.getStatus();
        RegistrationStatus next = request.status();
        if (current == next) {
            return CompanyStudentRow.of(r);
        }
        if (!current.canMoveTo(next)) {
            throw ApiException.conflict("Cannot change status from " + current + " to " + next
                    + (current.allowedNext().isEmpty() ? " (final status; ask the admin to correct it)" : ""));
        }
        r.setStatus(next);
        return CompanyStudentRow.of(r);
    }

    private Long requireCompany(AuthUser user) {
        if (user.companyId() == null) {
            throw ApiException.forbidden("This login is not linked to a company");
        }
        return user.companyId();
    }
}
