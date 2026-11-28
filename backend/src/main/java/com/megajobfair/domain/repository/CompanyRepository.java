package com.megajobfair.domain.repository;

import com.megajobfair.domain.entity.Company;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    /** All companies with their accepted qualifications loaded in the same query. */
    @EntityGraph(attributePaths = "courses")
    List<Company> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "courses")
    @Query("select c from Company c where c.id = :id")
    Optional<Company> findWithCoursesById(@Param("id") Long id);

    boolean existsByNameIgnoreCase(String name);

    Optional<Company> findByNameIgnoreCase(String name);

    long countByAbsentTrue();

    /** Companies that accept one qualification (used for the form sections and the eligibility export). */
    @Query("select c from Company c join c.courses co where co.id = :courseId order by c.name")
    List<Company> findByCourseId(@Param("courseId") Long courseId);

    /**
     * Help desk options: companies that accept the student's qualification, are present,
     * and are not already one of the student's companies.
     */
    @Query("""
            select c from Company c join c.courses co
            where co.id = :courseId
              and c.absent = false
              and c.id not in (select r.company.id from Registration r where r.student.id = :studentId)
            order by c.name
            """)
    List<Company> findReplacementOptions(@Param("courseId") Long courseId, @Param("studentId") Long studentId);
}
