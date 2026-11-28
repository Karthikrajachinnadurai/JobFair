package com.megajobfair.company;

import com.megajobfair.company.dto.CompanyInfo;
import com.megajobfair.company.dto.CompanyStudentRow;
import com.megajobfair.domain.enums.RegistrationStatus;
import com.megajobfair.security.AuthUser;
import com.megajobfair.shared.StatusRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Company portal. Requires role COMPANY; always limited to the login's own company. */
@RestController
@RequestMapping("/api/company")
public class CompanyPortalController {

    private final CompanyPortalService service;

    public CompanyPortalController(CompanyPortalService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public CompanyInfo me(@AuthenticationPrincipal AuthUser user) {
        return service.me(user);
    }

    /** ?status=PENDING|SHORTLISTED|SELECTED|REJECTED &search=name (both optional) */
    @GetMapping("/students")
    public List<CompanyStudentRow> students(@AuthenticationPrincipal AuthUser user,
                                            @RequestParam(required = false) RegistrationStatus status,
                                            @RequestParam(required = false) String search) {
        return service.students(user, status, search);
    }

    /** Body: { "status": "SHORTLISTED" } */
    @PatchMapping("/registrations/{id}")
    public CompanyStudentRow changeStatus(@AuthenticationPrincipal AuthUser user,
                                          @PathVariable Long id,
                                          @Valid @RequestBody StatusRequest request) {
        return service.changeStatus(user, id, request);
    }
}
