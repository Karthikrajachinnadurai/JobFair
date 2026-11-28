package com.megajobfair.shared;

import com.megajobfair.common.ApiException;
import com.megajobfair.domain.entity.Company;
import com.megajobfair.domain.entity.Course;
import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.entity.Student;
import com.megajobfair.domain.repository.RegistrationRepository;
import org.springframework.stereotype.Component;

/**
 * The rules for giving a candidate a company, shared by the help desk and the admin
 * so they are written once:
 *  - at most 5 companies per candidate,
 *  - the company must accept the candidate's qualification,
 *  - the company must be present (not absent),
 *  - the same company cannot be chosen twice.
 */
@Component
public class RegistrationRules {

    public static final int MAX_COMPANIES = 5;

    private final RegistrationRepository registrationRepository;

    public RegistrationRules(RegistrationRepository registrationRepository) {
        this.registrationRepository = registrationRepository;
    }

    /** Present + eligible for the candidate's qualification. */
    public void checkCanChoose(Student student, Company company) {
        if (company.isAbsent()) {
            throw ApiException.conflict(company.getName() + " is marked absent and cannot be chosen");
        }
        Course course = student.getCourse();
        if (!company.accepts(course)) {
            throw ApiException.conflict(company.getName() + " does not accept " + course.getName() + " candidates");
        }
    }

    public void checkRoomForOneMore(Student student) {
        if (registrationRepository.countByStudent_Id(student.getId()) >= MAX_COMPANIES) {
            throw ApiException.conflict(student.getName() + " already has " + MAX_COMPANIES + " companies (the maximum)");
        }
    }

    /** Adds the company to the candidate (status PENDING). */
    public Registration add(Student student, Company company) {
        if (registrationRepository.findByStudent_IdAndCompany_Id(student.getId(), company.getId()).isPresent()) {
            throw ApiException.conflict(student.getName() + " has already chosen " + company.getName());
        }
        return registrationRepository.save(new Registration(student, company));
    }
}
