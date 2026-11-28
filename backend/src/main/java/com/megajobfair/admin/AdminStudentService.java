package com.megajobfair.admin;

import com.megajobfair.admin.dto.AddCompanyRequest;
import com.megajobfair.admin.dto.StudentCreateRequest;
import com.megajobfair.admin.dto.StudentDetailResponse;
import com.megajobfair.admin.dto.StudentSummary;
import com.megajobfair.admin.dto.StudentUpdateRequest;
import com.megajobfair.common.ApiException;
import com.megajobfair.common.PageResponse;
import com.megajobfair.common.Text;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Course;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.entity.Student;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.CourseRepository;
import com.megajobfair.domain.repository.RegistrationChangeRepository;
import com.megajobfair.domain.repository.RegistrationRepository;
import com.megajobfair.domain.repository.StudentRepository;
import com.megajobfair.shared.ChangeView;
import com.megajobfair.shared.RegistrationRules;
import com.megajobfair.shared.StatusRequest;
import com.megajobfair.shared.StudentCompanyView;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin: candidates and their companies. The admin can do everything the help desk and the companies can,
 * plus corrections (add a walk-in candidate, edit details, add / remove a company, override a status).
 */
@Service
public class AdminStudentService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final CompanyRepository companyRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationChangeRepository changeRepository;
    private final RegistrationRules rules;

    public AdminStudentService(StudentRepository studentRepository,
                               CourseRepository courseRepository,
                               CompanyRepository companyRepository,
                               RegistrationRepository registrationRepository,
                               RegistrationChangeRepository changeRepository,
                               RegistrationRules rules) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.companyRepository = companyRepository;
        this.registrationRepository = registrationRepository;
        this.changeRepository = changeRepository;
        this.rules = rules;
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentSummary> search(String search, Long courseId, Long companyId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200),
                Sort.by("name").ascending());
        return PageResponse.of(
                studentRepository.search(Text.likePattern(search),
                        courseId == null ? -1 : courseId,
                        companyId == null ? -1 : companyId,
                        pageable),
                s -> new StudentSummary(s.getId(), s.getName(), s.getEmail(), s.getPhone(),
                        s.getCourse().getName(), s.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public StudentDetailResponse detail(Long id) {
        return toDetail(load(id));
    }

    /** Walk-in: the admin registers a candidate with 1 to 5 eligible companies. */
    @Transactional
    public StudentDetailResponse create(StudentCreateRequest r) {
        String email = Text.normalizeEmail(r.email());
        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("A candidate with email " + email + " already exists");
        }
        Set<Long> companyIds = new LinkedHashSet<>(r.companyIds());
        if (companyIds.size() > RegistrationRules.MAX_COMPANIES) {
            throw ApiException.badRequest("A candidate can choose at most " + RegistrationRules.MAX_COMPANIES + " companies");
        }

        Student s = new Student();
        s.setName(r.name().trim());
        s.setEmail(email);
        s.setPhone(Text.trimToNull(r.phone()));
        s.setCourse(loadCourse(r.courseId()));
        s = studentRepository.save(s);

        for (Long companyId : companyIds) {
            Company company = loadCompany(companyId);
            rules.checkCanChoose(s, company);
            rules.add(s, company);
        }
        return toDetail(s);
    }

    @Transactional
    public StudentDetailResponse update(Long id, StudentUpdateRequest r) {
        Student s = load(id);
        String email = Text.normalizeEmail(r.email());
        if (!s.getEmail().equalsIgnoreCase(email) && studentRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("A candidate with email " + email + " already exists");
        }
        s.setName(r.name().trim());
        s.setEmail(email);
        s.setPhone(Text.trimToNull(r.phone()));
        s.setCourse(loadCourse(r.courseId()));
        return toDetail(s);
    }

    /** Admin adds one more company (max 5, eligible, present, not already chosen). */
    @Transactional
    public StudentDetailResponse addCompany(Long studentId, AddCompanyRequest r) {
        Student s = studentRepository.findByIdForUpdate(studentId)
                .orElseThrow(() -> ApiException.notFound("Candidate not found"));
        rules.checkRoomForOneMore(s);
        Company company = loadCompany(r.companyId());
        rules.checkCanChoose(s, company);
        rules.add(s, company);
        return toDetail(s);
    }

    /** Admin removes one company from a candidate (at least one must stay). */
    @Transactional
    public StudentDetailResponse removeRegistration(Long registrationId) {
        Registration r = registrationRepository.findWithStudentAndCompanyById(registrationId)
                .orElseThrow(() -> ApiException.notFound("Registration not found"));
        Student s = studentRepository.findByIdForUpdate(r.getStudent().getId())
                .orElseThrow(() -> ApiException.notFound("Candidate not found"));
        if (registrationRepository.countByStudent_Id(s.getId()) <= 1) {
            throw ApiException.conflict("A candidate must keep at least one company");
        }
        registrationRepository.delete(r);
        return toDetail(s);
    }

    /** Admin override: any status, in any direction (to correct a company's mistake). */
    @Transactional
    public StudentCompanyView setStatus(Long registrationId, StatusRequest request) {
        Registration r = registrationRepository.findWithStudentAndCompanyById(registrationId)
                .orElseThrow(() -> ApiException.notFound("Registration not found"));
        r.setStatus(request.status());
        return StudentCompanyView.of(r);
    }

    // ---------- helpers ----------

    private Student load(Long id) {
        return studentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Candidate not found"));
    }

    private Course loadCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> ApiException.notFound("Qualification not found"));
    }

    private Company loadCompany(Long id) {
        return companyRepository.findWithCoursesById(id)
                .orElseThrow(() -> ApiException.notFound("Company " + id + " not found"));
    }

    private StudentDetailResponse toDetail(Student s) {
        registrationRepository.flush();
        List<StudentCompanyView> companies = registrationRepository.findByStudent_IdOrderByIdAsc(s.getId()).stream()
                .map(StudentCompanyView::of).toList();
        List<ChangeView> changes = changeRepository.findByStudent_IdOrderByChangedAtDesc(s.getId()).stream()
                .map(ChangeView::of).toList();
        Course c = s.getCourse();
        return new StudentDetailResponse(s.getId(), s.getName(), s.getEmail(), s.getPhone(),
                c.getId(), c.getName(), s.getCreatedAt(), companies, changes);
    }
}
