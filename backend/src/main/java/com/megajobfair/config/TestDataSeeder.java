package com.megajobfair.config;

import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Course;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.entity.Student;
import com.megajobfair.domain.entity.User;
import com.megajobfair.domain.enums.Role;
import com.megajobfair.domain.repository.CompanyRepository;
import com.megajobfair.domain.repository.CourseRepository;
import com.megajobfair.domain.repository.RegistrationRepository;
import com.megajobfair.domain.repository.StudentRepository;
import com.megajobfair.domain.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Test data (SEED_TEST_DATA=true, the default). Each part only runs on an empty table,
 * so restarting never duplicates anything.
 *
 *  - the 17 qualifications, spelled exactly as in the Google Form
 *  - "Company 1" ... "Company 70": company i accepts qualification number k when (i + k) % 4 == 0,
 *    so every qualification has 17 or 18 companies (always enough to pick 5)
 *  - one COMPANY login per company: company1@jobfair.local ... (password = SEED_COMPANY_PASSWORD)
 *  - two HELPDESK logins: helpdesk1@jobfair.local, helpdesk2@jobfair.local (password = SEED_HELPDESK_PASSWORD)
 *  - 20 test candidates with 3 to 5 companies each (SEED_TEST_STUDENTS=true)
 */
@Component
@Order(2)
public class TestDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TestDataSeeder.class);

    /** Exactly the options of "Highest Qualification" in the Google Form. Do not rename. */
    static final List<String> COURSES = List.of(
            "10", "12", "B.E/B.Tech", "B.sc", "B.Com", "BBA", "BA", "BCA", "B.Ed",
            "ME", "M.Tech", "M.Sc", "M.Com", "MBA", "MCA", "Phd", "ITI");

    private static final int COMPANY_COUNT = 70;
    private static final int TEST_STUDENTS = 20;

    private final CourseRepository courseRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final RegistrationRepository registrationRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final boolean testStudents;
    private final String companyPassword;
    private final String helpdeskPassword;

    public TestDataSeeder(CourseRepository courseRepository,
                          CompanyRepository companyRepository,
                          UserRepository userRepository,
                          StudentRepository studentRepository,
                          RegistrationRepository registrationRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.seed.enabled:true}") boolean enabled,
                          @Value("${app.seed.test-students:true}") boolean testStudents,
                          @Value("${app.seed.company-password:}") String companyPassword,
                          @Value("${app.seed.helpdesk-password:}") String helpdeskPassword) {
        this.courseRepository = courseRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.registrationRepository = registrationRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.testStudents = testStudents;
        this.companyPassword = companyPassword;
        this.helpdeskPassword = helpdeskPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (companyPassword.length() < 8 || helpdeskPassword.length() < 8) {
            throw new IllegalStateException("SEED_TEST_DATA is on: set SEED_COMPANY_PASSWORD and SEED_HELPDESK_PASSWORD"
                    + " (at least 8 characters each), or set SEED_TEST_DATA=false");
        }
        List<Course> courses = seedCourses();
        seedCompanies(courses);
        seedHelpdeskUsers();
        if (testStudents) {
            seedStudents(courses);
        }
    }

    private List<Course> seedCourses() {
        if (courseRepository.count() == 0) {
            for (String name : COURSES) {
                courseRepository.save(new Course(name));
            }
            log.info("Seeded {} qualifications", COURSES.size());
        }
        return courseRepository.findAllByOrderByIdAsc();
    }

    private void seedCompanies(List<Course> courses) {
        if (companyRepository.count() > 0) {
            return;
        }
        // BCrypt is slow on purpose: hash the shared test password once, not 70 times
        String hash = passwordEncoder.encode(companyPassword);
        for (int i = 1; i <= COMPANY_COUNT; i++) {
            Company c = new Company();
            c.setName("Company " + i);
            Set<Course> accepted = new HashSet<>();
            for (int k = 0; k < courses.size(); k++) {
                if ((i + k) % 4 == 0) {
                    accepted.add(courses.get(k));
                }
            }
            c.setCourses(accepted);
            c = companyRepository.save(c);

            User login = new User();
            login.setEmail("company" + i + "@jobfair.local");
            login.setPasswordHash(hash);
            login.setRole(Role.COMPANY);
            login.setCompany(c);
            userRepository.save(login);
        }
        log.info("Seeded {} companies with logins company1..{}@jobfair.local", COMPANY_COUNT, COMPANY_COUNT);
    }

    private void seedHelpdeskUsers() {
        if (userRepository.existsByRole(Role.HELPDESK)) {
            return;
        }
        String hash = passwordEncoder.encode(helpdeskPassword);
        for (int i = 1; i <= 2; i++) {
            User u = new User();
            u.setEmail("helpdesk" + i + "@jobfair.local");
            u.setPasswordHash(hash);
            u.setRole(Role.HELPDESK);
            userRepository.save(u);
        }
        log.info("Seeded help desk logins helpdesk1@jobfair.local, helpdesk2@jobfair.local");
    }

    private void seedStudents(List<Course> courses) {
        if (studentRepository.count() > 0) {
            return;
        }
        for (int k = 1; k <= TEST_STUDENTS; k++) {
            Course course = courses.get((k - 1) % courses.size());
            Student s = new Student();
            s.setName("Test Student " + k);
            s.setEmail("teststudent" + k + "@example.com");
            s.setPhone("90000000" + String.format("%02d", k));
            s.setCourse(course);
            s = studentRepository.save(s);

            List<Company> eligible = companyRepository.findByCourseId(course.getId());
            int howMany = Math.min(eligible.size(), 3 + (k % 3));   // 3, 4 or 5 companies
            for (int j = 0; j < howMany; j++) {
                Company c = eligible.get((k + j) % eligible.size());
                if (registrationRepository.findByStudent_IdAndCompany_Id(s.getId(), c.getId()).isEmpty()) {
                    registrationRepository.save(new Registration(s, c));
                }
            }
        }
        log.info("Seeded {} test candidates (teststudent1..{}@example.com)", TEST_STUDENTS, TEST_STUDENTS);
    }
}
