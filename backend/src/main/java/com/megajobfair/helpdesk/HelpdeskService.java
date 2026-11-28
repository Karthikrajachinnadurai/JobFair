package com.megajobfair.helpdesk;

import com.megajobfair.common.ApiException;
import com.megajobfair.common.Text;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.entity.RegistrationChange;
import com.megajobfair.domain.entity.Student;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.RegistrationChangeRepository;
import com.megajobfair.domain.repository.RegistrationRepository;
import com.megajobfair.domain.repository.StudentRepository;
import com.megajobfair.domain.repository.UserRepository;
import com.megajobfair.helpdesk.dto.CompanyOption;
import com.megajobfair.helpdesk.dto.HelpdeskStudentDetail;
import com.megajobfair.helpdesk.dto.HelpdeskStudentSummary;
import com.megajobfair.helpdesk.dto.ReplaceRequest;
import com.megajobfair.security.AuthUser;
import com.megajobfair.shared.ChangeView;
import com.megajobfair.shared.RegistrationRules;
import com.megajobfair.shared.StudentCompanyView;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Help desk: find a candidate and replace a company that is marked absent.
 *
 * The rules are enforced here, not only in the UI:
 *  1. only an ABSENT company can be removed (a present company never),
 *  2. the new company must accept the candidate's qualification, must be present,
 *     and must not already be one of the candidate's companies,
 *  3. remove + add happen in ONE transaction, so the candidate keeps the same number of companies,
 *  4. every replacement is written to registration_changes (who, when, removed, added).
 */
@Service
public class HelpdeskService {

    private static final int SEARCH_LIMIT = 20;

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationChangeRepository changeRepository;
    private final UserRepository userRepository;
    private final RegistrationRules rules;

    public HelpdeskService(StudentRepository studentRepository,
                           CompanyRepository companyRepository,
                           RegistrationRepository registrationRepository,
                           RegistrationChangeRepository changeRepository,
                           UserRepository userRepository,
                           RegistrationRules rules) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.registrationRepository = registrationRepository;
        this.changeRepository = changeRepository;
        this.userRepository = userRepository;
        this.rules = rules;
    }

    /** Search by name, email or phone. At least 2 characters, at most 20 results. */
    @Transactional(readOnly = true)
    public List<HelpdeskStudentSummary> search(String search) {
        if (search == null || search.trim().length() < 2) {
            throw ApiException.badRequest("Type at least 2 characters of the name, email or phone");
        }
        List<Student> students = studentRepository.search(Text.likePattern(search), -1, -1,
                PageRequest.of(0, SEARCH_LIMIT, Sort.by("name").ascending())).getContent();
        if (students.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Registration>> byStudent = registrationRepository
                .findByStudent_IdIn(students.stream().map(Student::getId).toList()).stream()
                .collect(Collectors.groupingBy(r -> r.getStudent().getId()));
        return students.stream().map(s -> {
            List<Registration> regs = byStudent.getOrDefault(s.getId(), List.of());
            boolean anyAbsent = regs.stream().anyMatch(r -> r.getCompany().isAbsent());
            return new HelpdeskStudentSummary(s.getId(), s.getName(), s.getEmail(), s.getPhone(),
                    s.getCourse().getName(), regs.size(), anyAbsent);
        }).toList();
    }

    @Transactional(readOnly = true)
    public HelpdeskStudentDetail detail(Long studentId) {
        return toDetail(load(studentId));
    }

    /** Companies the candidate may switch to: eligible, present, not already chosen. */
    @Transactional(readOnly = true)
    public List<CompanyOption> options(Long studentId) {
        Student s = load(studentId);
        return companyRepository.findReplacementOptions(s.getCourse().getId(), s.getId()).stream()
                .map(c -> new CompanyOption(c.getId(), c.getName()))
                .toList();
    }

    /** Replace an absent company with a new one, as one all-or-nothing operation. */
    @Transactional
    public HelpdeskStudentDetail replace(Long studentId, ReplaceRequest request, AuthUser volunteer) {
        // Lock the candidate so two volunteers cannot change the same candidate at the same time
        Student s = studentRepository.findByIdForUpdate(studentId)
                .orElseThrow(() -> ApiException.notFound("Candidate not found"));

        if (request.removeCompanyId().equals(request.addCompanyId())) {
            throw ApiException.badRequest("The new company must be different from the one being removed");
        }

        // Rule 1: the removed company must be one of the candidate's companies AND be absent
        Registration old = registrationRepository
                .findByStudent_IdAndCompany_Id(s.getId(), request.removeCompanyId())
                .orElseThrow(() -> ApiException.notFound("This company is not one of the candidate's companies"));
        Company removed = old.getCompany();
        if (!removed.isAbsent()) {
            throw ApiException.conflict(removed.getName()
                    + " is present. Only a company marked absent by the admin can be replaced.");
        }

        // Rule 2: the new company must be eligible, present and not already chosen
        Company added = companyRepository.findWithCoursesById(request.addCompanyId())
                .orElseThrow(() -> ApiException.notFound("New company not found"));
        rules.checkCanChoose(s, added);

        // Rule 3: remove + add together (this method is one transaction)
        registrationRepository.delete(old);
        registrationRepository.flush();
        rules.add(s, added);

        // Rule 4: change log
        changeRepository.save(new RegistrationChange(s, removed, added,
                userRepository.getReferenceById(volunteer.id())));

        return toDetail(s);
    }

    private Student load(Long id) {
        return studentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Candidate not found"));
    }

    private HelpdeskStudentDetail toDetail(Student s) {
        registrationRepository.flush();
        List<StudentCompanyView> companies = registrationRepository.findByStudent_IdOrderByIdAsc(s.getId())
                .stream().map(StudentCompanyView::of).toList();
        List<ChangeView> changes = changeRepository.findByStudent_IdOrderByChangedAtDesc(s.getId())
                .stream().map(ChangeView::of).toList();
        return new HelpdeskStudentDetail(s.getId(), s.getName(), s.getEmail(), s.getPhone(),
                s.getCourse().getId(), s.getCourse().getName(), companies, changes);
    }
}
