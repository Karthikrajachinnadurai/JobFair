package com.megajobfair.domain.repository;

import com.megajobfair.domain.entity.Registration;
import com.megajobfair.domain.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    /** A candidate's companies. */
    @EntityGraph(attributePaths = "company")
    List<Registration> findByStudent_IdOrderByIdAsc(Long studentId);

    /** Companies of several candidates at once (help desk search results). */
    @EntityGraph(attributePaths = "company")
    List<Registration> findByStudent_IdIn(Collection<Long> studentIds);

    /** UNIQUE (student_id, company_id): at most one row. */
    @EntityGraph(attributePaths = "company")
    Optional<Registration> findByStudent_IdAndCompany_Id(Long studentId, Long companyId);

    @EntityGraph(attributePaths = {"student", "company"})
    @Query("select r from Registration r where r.id = :id")
    Optional<Registration> findWithStudentAndCompanyById(@Param("id") Long id);

    long countByStudent_Id(Long studentId);

    long countByCompany_Id(Long companyId);

    boolean existsByCompany_Id(Long companyId);

    /** Distinct candidates who have moved past PENDING (Appeared / Selected / Rejected) at least once. */
    @Query("""
            select count(distinct r.student.id)
            from Registration r
            where r.status <> com.megajobfair.domain.enums.RegistrationStatus.PENDING
            """)
    long countPresentCandidates();

    /** Company portal: its own candidates, filtered by status and by name/email. */
    @Query("""
            select r from Registration r
              join fetch r.student s
              join fetch s.course
            where r.company.id = :companyId
              and r.status in :statuses
              and (lower(s.name) like :pattern or lower(s.email) like :pattern)
            order by s.name
            """)
    List<Registration> findForCompany(@Param("companyId") Long companyId,
                                      @Param("statuses") Collection<RegistrationStatus> statuses,
                                      @Param("pattern") String pattern);

    /** Registrations per company and status (dashboard). */
    @Query("""
            select new com.megajobfair.domain.repository.CompanyStatusCount(r.company.id, r.status, count(r))
            from Registration r
            group by r.company.id, r.status
            """)
    List<CompanyStatusCount> countPerCompanyAndStatus();

    /** Registrations of ONE company per status (company portal header). */
    @Query("""
            select new com.megajobfair.domain.repository.CompanyStatusCount(r.company.id, r.status, count(r))
            from Registration r
            where r.company.id = :companyId
            group by r.company.id, r.status
            """)
    List<CompanyStatusCount> countPerStatusForCompany(@Param("companyId") Long companyId);

    /** Everything, for the CSV export. */
    @Query("""
            select r from Registration r
              join fetch r.student s
              join fetch s.course
              join fetch r.company
            order by s.name, r.id
            """)
    List<Registration> findAllForExport();
}
