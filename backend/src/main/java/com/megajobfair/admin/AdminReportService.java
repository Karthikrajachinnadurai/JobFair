package com.megajobfair.admin;

import com.megajobfair.admin.dto.DashboardResponse;
import com.megajobfair.admin.dto.DashboardResponse.CompanyStats;
import com.megajobfair.common.ApiException;
import com.megajobfair.common.PageResponse;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Course;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.entity.Student;
import com.megajobfair.domain.enums.RegistrationStatus;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.CompanyStatusCount;
import com.megajobfair.domain.repository.CourseRepository;
import com.megajobfair.domain.repository.RegistrationChangeRepository;
import com.megajobfair.domain.repository.RegistrationRepository;
import com.megajobfair.domain.repository.StudentRepository;
import com.megajobfair.shared.ChangeView;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Admin: dashboard, change log and CSV exports. */
@Service
public class AdminReportService {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final CourseRepository courseRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationChangeRepository changeRepository;

    public AdminReportService(StudentRepository studentRepository,
                              CompanyRepository companyRepository,
                              CourseRepository courseRepository,
                              RegistrationRepository registrationRepository,
                              RegistrationChangeRepository changeRepository) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.courseRepository = courseRepository;
        this.registrationRepository = registrationRepository;
        this.changeRepository = changeRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        Map<Long, Map<RegistrationStatus, Long>> counts = new HashMap<>();
        Map<RegistrationStatus, Long> totals = new EnumMap<>(RegistrationStatus.class);
        for (CompanyStatusCount row : registrationRepository.countPerCompanyAndStatus()) {
            counts.computeIfAbsent(row.companyId(), id -> new EnumMap<>(RegistrationStatus.class))
                    .put(row.status(), row.count());
            totals.merge(row.status(), row.count(), Long::sum);
        }
        List<Company> companies = companyRepository.findAllByOrderByNameAsc();
        List<CompanyStats> perCompany = companies.stream()
                .map(c -> {
                    Map<RegistrationStatus, Long> m = counts.getOrDefault(c.getId(), Map.of());
                    long total = m.values().stream().mapToLong(Long::longValue).sum();
                    return new CompanyStats(c.getId(), c.getName(), c.isAbsent(), total,
                            m.getOrDefault(RegistrationStatus.PENDING, 0L),
                            m.getOrDefault(RegistrationStatus.SHORTLISTED, 0L),
                            m.getOrDefault(RegistrationStatus.SELECTED, 0L),
                            m.getOrDefault(RegistrationStatus.REJECTED, 0L));
                })
                .toList();
        long totalRegistrations = totals.values().stream().mapToLong(Long::longValue).sum();
        long absentCompanies = companyRepository.countByAbsentTrue();
        long presentCompanies = Math.max(0L, companies.size() - absentCompanies);

        return new DashboardResponse(
                studentRepository.count(),
                registrationRepository.countPresentCandidates(),
                totalRegistrations,
                companies.size(),
                presentCompanies,
                absentCompanies,
                totals.getOrDefault(RegistrationStatus.PENDING, 0L),
                totals.getOrDefault(RegistrationStatus.SHORTLISTED, 0L),
                totals.getOrDefault(RegistrationStatus.SELECTED, 0L),
                totals.getOrDefault(RegistrationStatus.REJECTED, 0L),
                perCompany,
                studentRepository.countPerCourse());
    }

    @Transactional(readOnly = true)
    public PageResponse<ChangeView> changes(int page, int size) {
        return PageResponse.of(changeRepository.findAllByOrderByChangedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200))), ChangeView::of);
    }

    /**
     * CSV exports (open in Excel):
     *   registrations - one row per candidate per company
     *   companies     - one row per company with its counts
     *   eligibility   - one row per qualification with the companies that accept it
     *                   (Karthik builds the Google Form sections from this)
     */
    @Transactional(readOnly = true)
    public String exportCsv(String type) {
        return switch (type == null ? "registrations" : type.toLowerCase()) {
            case "registrations" -> registrationsCsv();
            case "companies" -> companiesCsv();
            case "eligibility" -> eligibilityCsv();
            default -> throw ApiException.badRequest("type must be registrations, companies or eligibility");
        };
    }

    private String registrationsCsv() {
        StringBuilder sb = new StringBuilder();
        line(sb, "Candidate", "Email", "Phone", "Qualification", "Company", "Company absent", "Status", "Registered at");
        for (Registration r : registrationRepository.findAllForExport()) {
            Student s = r.getStudent();
            Company c = r.getCompany();
            line(sb, s.getName(), s.getEmail(), s.getPhone(), s.getCourse().getName(), c.getName(),
                    c.isAbsent() ? "yes" : "no", statusLabel(r.getStatus()), String.valueOf(s.getCreatedAt()));
        }
        return sb.toString();
    }

    private String companiesCsv() {
        DashboardResponse d = dashboard();
        Map<Long, Company> byId = companyRepository.findAllByOrderByNameAsc().stream()
                .collect(Collectors.toMap(Company::getId, c -> c));
        StringBuilder sb = new StringBuilder();
        line(sb, "Company", "Absent", "Qualifications", "Registered", "Appeared", "Selected", "Rejected");
        for (CompanyStats s : d.perCompany()) {
            Company c = byId.get(s.companyId());
            String quals = c.getCourses().stream().map(Course::getName).sorted().collect(Collectors.joining(" | "));
            line(sb, c.getName(), c.isAbsent() ? "yes" : "no", quals, String.valueOf(s.total()),
                    String.valueOf(s.shortlisted()), String.valueOf(s.selected()), String.valueOf(s.rejected()));
        }
        return sb.toString();
    }

    private static String statusLabel(RegistrationStatus status) {
        return switch (status) {
            case PENDING -> "Applied";
            case SHORTLISTED -> "Appeared";
            case SELECTED -> "Selected";
            case REJECTED -> "Rejected";
        };
    }

    private String eligibilityCsv() {
        StringBuilder sb = new StringBuilder();
        line(sb, "Qualification", "Number of companies", "Companies (exact names for the Google Form)");
        for (Course course : courseRepository.findAllByOrderByIdAsc()) {
            List<Company> companies = companyRepository.findByCourseId(course.getId());
            line(sb, course.getName(), String.valueOf(companies.size()),
                    companies.stream().map(Company::getName).collect(Collectors.joining(", ")));
        }
        return sb.toString();
    }

    /** One CSV line; values with commas, quotes or line breaks are quoted. */
    private static void line(StringBuilder sb, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String v = values[i] == null ? "" : values[i];
            // a leading = + - @ would make Excel run it as a formula
            if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
                v = "'" + v;
            }
            if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
                v = "\"" + v.replace("\"", "\"\"") + "\"";
            }
            sb.append(v);
        }
        sb.append("\r\n");
    }
}
