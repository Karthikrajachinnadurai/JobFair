package com.megajobfair.domain.repository;

import com.megajobfair.domain.entity.RegistrationChange;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistrationChangeRepository extends JpaRepository<RegistrationChange, Long> {

    @EntityGraph(attributePaths = {"student", "removedCompany", "addedCompany", "changedBy"})
    List<RegistrationChange> findByStudent_IdOrderByChangedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "removedCompany", "addedCompany", "changedBy"})
    Page<RegistrationChange> findAllByOrderByChangedAtDesc(Pageable pageable);
}
