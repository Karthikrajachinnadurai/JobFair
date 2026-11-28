package com.megajobfair.admin;

import com.megajobfair.admin.dto.AddCompanyRequest;
import com.megajobfair.admin.dto.StudentCreateRequest;
import com.megajobfair.admin.dto.StudentDetailResponse;
import com.megajobfair.admin.dto.StudentSummary;
import com.megajobfair.admin.dto.StudentUpdateRequest;
import com.megajobfair.common.PageResponse;
import com.megajobfair.shared.StatusRequest;
import com.megajobfair.shared.StudentCompanyView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Admin: students and their companies. Requires role ADMIN. */
@RestController
@RequestMapping("/api/admin")
public class AdminStudentController {

    private final AdminStudentService service;

    public AdminStudentController(AdminStudentService service) {
        this.service = service;
    }

    /** ?search=name/email/phone &courseId= &companyId= &page=0 &size=50 (all optional) */
    @GetMapping("/students")
    public PageResponse<StudentSummary> search(@RequestParam(required = false) String search,
                                               @RequestParam(required = false) Long courseId,
                                               @RequestParam(required = false) Long companyId,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "50") int size) {
        return service.search(search, courseId, companyId, page, size);
    }

    @GetMapping("/students/{id}")
    public StudentDetailResponse detail(@PathVariable Long id) {
        return service.detail(id);
    }

    /** Walk-in candidate added by the admin, with 1 to 5 companies. */
    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDetailResponse create(@Valid @RequestBody StudentCreateRequest request) {
        return service.create(request);
    }

    @PutMapping("/students/{id}")
    public StudentDetailResponse update(@PathVariable Long id, @Valid @RequestBody StudentUpdateRequest request) {
        return service.update(id, request);
    }

    /** Body: { "companyId": 12 } */
    @PostMapping("/students/{id}/companies")
    public StudentDetailResponse addCompany(@PathVariable Long id, @Valid @RequestBody AddCompanyRequest request) {
        return service.addCompany(id, request);
    }

    /** Remove one company from a candidate. */
    @DeleteMapping("/registrations/{registrationId}")
    public StudentDetailResponse removeRegistration(@PathVariable Long registrationId) {
        return service.removeRegistration(registrationId);
    }

    /** Override a status. Body: { "status": "SELECTED" } */
    @PatchMapping("/registrations/{registrationId}/status")
    public StudentCompanyView setStatus(@PathVariable Long registrationId, @Valid @RequestBody StatusRequest request) {
        return service.setStatus(registrationId, request);
    }
}
