package com.megajobfair.admin;

import com.megajobfair.admin.dto.CompanyRequest;
import com.megajobfair.admin.dto.CompanyResponse;
import com.megajobfair.admin.dto.CourseIdsRequest;
import com.megajobfair.admin.dto.CourseRequest;
import com.megajobfair.admin.dto.CourseResponse;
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

import java.util.List;

/** Admin: companies and qualifications. Requires role ADMIN. */
@RestController
@RequestMapping("/api/admin")
public class AdminCompanyController {

    private final AdminCompanyService service;

    public AdminCompanyController(AdminCompanyService service) {
        this.service = service;
    }

    // ---------- companies ----------

    /** ?search=company 1  &absent=true|false (both optional) */
    @GetMapping("/companies")
    public List<CompanyResponse> list(@RequestParam(required = false) String search,
                                      @RequestParam(required = false) Boolean absent) {
        return service.list(search, absent);
    }

    @GetMapping("/companies/{id}")
    public CompanyResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/companies")
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyResponse create(@Valid @RequestBody CompanyRequest request) {
        return service.create(request);
    }

    @PutMapping("/companies/{id}")
    public CompanyResponse update(@PathVariable Long id, @Valid @RequestBody CompanyRequest request) {
        return service.update(id, request);
    }

    /** Mark absent (value=true) or present again (value=false). */
    @PatchMapping("/companies/{id}/absent")
    public CompanyResponse setAbsent(@PathVariable Long id, @RequestParam boolean value) {
        return service.setAbsent(id, value);
    }

    /** Which qualifications the company accepts. Body: { "courseIds": [1, 2] } */
    @PutMapping("/companies/{id}/courses")
    public CompanyResponse setCourses(@PathVariable Long id, @Valid @RequestBody CourseIdsRequest request) {
        return service.setCourses(id, request.courseIds());
    }

    @DeleteMapping("/companies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    // ---------- qualifications ----------

    @GetMapping("/courses")
    public List<CourseResponse> courses() {
        return service.listCourses();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(@Valid @RequestBody CourseRequest request) {
        return service.createCourse(request);
    }

    @PutMapping("/courses/{id}")
    public CourseResponse renameCourse(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return service.renameCourse(id, request);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        service.deleteCourse(id);
    }
}
