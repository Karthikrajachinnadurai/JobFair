package com.megajobfair.admin;

import com.megajobfair.admin.dto.CompanyRequest;
import com.megajobfair.admin.dto.CompanyResponse;
import com.megajobfair.admin.dto.CourseRequest;
import com.megajobfair.admin.dto.CourseResponse;
import com.megajobfair.common.ApiException;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Course;
import com.megajobfair.domain.entity.User;
import com.megajobfair.domain.enums.Role;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.CompanyStatusCount;
import com.megajobfair.domain.repository.CourseRepository;
import com.megajobfair.domain.repository.NamedCount;
import com.megajobfair.domain.repository.RegistrationRepository;
import com.megajobfair.domain.repository.StudentRepository;
import com.megajobfair.domain.repository.UserRepository;
import com.megajobfair.shared.CourseRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Admin: companies, qualifications and which qualifications each company accepts. */
@Service
public class AdminCompanyService {

    private final CompanyRepository companyRepository;
    private final CourseRepository courseRepository;
    private final RegistrationRepository registrationRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public AdminCompanyService(CompanyRepository companyRepository,
                               CourseRepository courseRepository,
                               RegistrationRepository registrationRepository,
                               StudentRepository studentRepository,
                               UserRepository userRepository) {
        this.companyRepository = companyRepository;
        this.courseRepository = courseRepository;
        this.registrationRepository = registrationRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    // ===================== companies =====================

    @Transactional(readOnly = true)
    public List<CompanyResponse> list(String search, Boolean absent) {
        String text = search == null ? "" : search.trim().toLowerCase();
        Map<Long, Long> students = new HashMap<>();
        for (CompanyStatusCount row : registrationRepository.countPerCompanyAndStatus()) {
            students.merge(row.companyId(), row.count(), Long::sum);
        }
        Map<Long, List<String>> logins = userRepository.findByRoleOrderByEmailAsc(Role.COMPANY).stream()
                .collect(Collectors.groupingBy(u -> u.getCompany().getId(),
                        Collectors.mapping(User::getEmail, Collectors.toList())));

        return companyRepository.findAllByOrderByNameAsc().stream()
                .filter(c -> text.isEmpty() || c.getName().toLowerCase().contains(text))
                .filter(c -> absent == null || c.isAbsent() == absent)
                .map(c -> toResponse(c, students.getOrDefault(c.getId(), 0L), logins.getOrDefault(c.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse get(Long id) {
        return toResponse(load(id));
    }

    @Transactional
    public CompanyResponse create(CompanyRequest request) {
        String name = request.name().trim();
        if (companyRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A company named '" + name + "' already exists");
        }
        Company company = new Company();
        company.setName(name);
        company.setCourses(resolveCourses(request.courseIds()));
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public CompanyResponse update(Long id, CompanyRequest request) {
        Company company = load(id);
        String name = request.name().trim();
        if (!company.getName().equalsIgnoreCase(name) && companyRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A company named '" + name + "' already exists");
        }
        company.setName(name);
        if (request.courseIds() != null) {
            company.setCourses(resolveCourses(request.courseIds()));
        }
        return toResponse(company);
    }

    /** Absent companies are announced on the mic; the help desk can then replace them for each candidate. */
    @Transactional
    public CompanyResponse setAbsent(Long id, boolean value) {
        Company company = load(id);
        company.setAbsent(value);
        return toResponse(company);
    }

    @Transactional
    public CompanyResponse setCourses(Long id, List<Long> courseIds) {
        Company company = load(id);
        company.setCourses(resolveCourses(courseIds));
        return toResponse(company);
    }

    /** Only a company nobody chose and without logins can be deleted; otherwise mark it absent. */
    @Transactional
    public void delete(Long id) {
        Company company = load(id);
        if (registrationRepository.existsByCompany_Id(id)) {
            throw ApiException.conflict(company.getName() + " has candidates. Mark it absent instead of deleting it.");
        }
        if (userRepository.existsByCompany_Id(id)) {
            throw ApiException.conflict(company.getName() + " still has logins. Delete them first.");
        }
        companyRepository.delete(company);
    }

    // ===================== qualifications =====================

    @Transactional(readOnly = true)
    public List<CourseResponse> listCourses() {
        Map<Long, Long> students = studentRepository.countPerCourse().stream()
                .collect(Collectors.toMap(NamedCount::id, NamedCount::count));
        return courseRepository.findAllByOrderByIdAsc().stream()
                .map(c -> new CourseResponse(c.getId(), c.getName(), students.getOrDefault(c.getId(), 0L),
                        companyRefs(c.getId())))
                .toList();
    }

    @Transactional
    public CourseResponse createCourse(CourseRequest request) {
        String name = request.name().trim();
        if (courseRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Qualification '" + name + "' already exists");
        }
        Course course = courseRepository.save(new Course(name));
        return new CourseResponse(course.getId(), course.getName(), 0, List.of());
    }

    /** Renaming breaks the form sync unless the Google Form option is renamed to the same text. */
    @Transactional
    public CourseResponse renameCourse(Long id, CourseRequest request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Qualification not found"));
        String name = request.name().trim();
        if (!course.getName().equalsIgnoreCase(name) && courseRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Qualification '" + name + "' already exists");
        }
        course.setName(name);
        return new CourseResponse(course.getId(), course.getName(), studentRepository.countByCourse_Id(id), companyRefs(id));
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Qualification not found"));
        if (studentRepository.countByCourse_Id(id) > 0) {
            throw ApiException.conflict("Candidates have the qualification '" + course.getName() + "'; it cannot be deleted");
        }
        for (Company c : companyRepository.findByCourseId(id)) {
            c.getCourses().removeIf(x -> x.getId().equals(id));
        }
        courseRepository.delete(course);
    }

    // ===================== helpers =====================

    private Company load(Long id) {
        return companyRepository.findWithCoursesById(id)
                .orElseThrow(() -> ApiException.notFound("Company not found"));
    }

    private List<CourseRef> companyRefs(Long courseId) {
        return companyRepository.findByCourseId(courseId).stream()
                .map(co -> new CourseRef(co.getId(), co.getName()))
                .toList();
    }

    private Set<Course> resolveCourses(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        Set<Long> wanted = new LinkedHashSet<>(ids);
        List<Course> found = courseRepository.findAllById(wanted);
        if (found.size() != wanted.size()) {
            throw ApiException.badRequest("One or more qualification ids do not exist");
        }
        return new HashSet<>(found);
    }

    private CompanyResponse toResponse(Company c) {
        List<String> logins = userRepository.findByCompany_IdOrderByEmailAsc(c.getId()).stream()
                .map(User::getEmail).toList();
        return toResponse(c, registrationRepository.countByCompany_Id(c.getId()), logins);
    }

    private CompanyResponse toResponse(Company c, long students, List<String> logins) {
        List<CourseRef> courses = c.getCourses().stream()
                .sorted(Comparator.comparing(Course::getId))
                .map(x -> new CourseRef(x.getId(), x.getName()))
                .toList();
        return new CompanyResponse(c.getId(), c.getName(), c.isAbsent(), courses, students, logins);
    }
}
