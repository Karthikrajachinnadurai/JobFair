package com.megajobfair.domain.repository;

import com.megajobfair.domain.entity.Student;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByEmailIgnoreCase(String email);

    long countByCourse_Id(Long courseId);

    /**
     * Search by name, email or phone (pattern is "%text%" in lower case; "%%" matches everyone).
     * courseId / companyId = -1 means "no filter". A sentinel is used instead of null because
     * PostgreSQL cannot guess the type of a parameter that is only compared with NULL.
     */
    @Query(value = """
            select s from Student s left join s.course c
            where (lower(s.name) like :pattern or lower(s.email) like :pattern or s.phone like :pattern)
              and (:courseId = -1 or c.id = :courseId)
              and (:companyId = -1 or exists (select r.id from Registration r
                                              where r.student = s and r.company.id = :companyId))
            """,
            countQuery = """
            select count(s) from Student s left join s.course c
            where (lower(s.name) like :pattern or lower(s.email) like :pattern or s.phone like :pattern)
              and (:courseId = -1 or c.id = :courseId)
              and (:companyId = -1 or exists (select r.id from Registration r
                                              where r.student = s and r.company.id = :companyId))
            """)
    Page<Student> search(@Param("pattern") String pattern,
                         @Param("courseId") long courseId,
                         @Param("companyId") long companyId,
                         Pageable pageable);

    /**
     * Loads the student and LOCKS the row until the transaction ends. Two help desk volunteers
     * replacing companies for the same student at the same moment are handled one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s where s.id = :id")
    Optional<Student> findByIdForUpdate(@Param("id") Long id);

    /** Number of students per qualification, for the dashboard. */
    @Query("""
            select new com.megajobfair.domain.repository.NamedCount(c.id, c.name, count(s))
            from Course c left join Student s on s.course = c
            group by c.id, c.name
            order by c.id
            """)
    List<NamedCount> countPerCourse();
}
