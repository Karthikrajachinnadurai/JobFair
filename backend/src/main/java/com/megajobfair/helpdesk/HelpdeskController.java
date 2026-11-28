package com.megajobfair.helpdesk;

import com.megajobfair.helpdesk.dto.CompanyOption;
import com.megajobfair.helpdesk.dto.HelpdeskStudentDetail;
import com.megajobfair.helpdesk.dto.HelpdeskStudentSummary;
import com.megajobfair.helpdesk.dto.ReplaceRequest;
import com.megajobfair.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Help desk portal. Requires role HELPDESK or ADMIN. */
@RestController
@RequestMapping("/api/helpdesk")
public class HelpdeskController {

    private final HelpdeskService service;

    public HelpdeskController(HelpdeskService service) {
        this.service = service;
    }

    /** ?search=ravi (name, email or phone; at least 2 characters) */
    @GetMapping("/students")
    public List<HelpdeskStudentSummary> search(@RequestParam String search) {
        return service.search(search);
    }

    @GetMapping("/students/{id}")
    public HelpdeskStudentDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    /** Companies the student can switch to. */
    @GetMapping("/students/{id}/options")
    public List<CompanyOption> options(@PathVariable Long id) {
        return service.options(id);
    }

    /** Replace an absent company. Body: { "removeCompanyId": 3, "addCompanyId": 11 } */
    @PostMapping("/students/{id}/replace")
    public HelpdeskStudentDetail replace(@PathVariable Long id,
                                         @Valid @RequestBody ReplaceRequest request,
                                         @AuthenticationPrincipal AuthUser user) {
        return service.replace(id, request, user);
    }
}
