package com.megajobfair.domain.repository;

import com.megajobfair.domain.entity.User;
import com.megajobfair.domain.enums.Role;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "company")
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    boolean existsByCompany_Id(Long companyId);

    @EntityGraph(attributePaths = "company")
    List<User> findAllByOrderByRoleAscEmailAsc();

    long countByRole(Role role);

    @EntityGraph(attributePaths = "company")
    List<User> findByRoleOrderByEmailAsc(Role role);

    @EntityGraph(attributePaths = "company")
    List<User> findByCompany_IdOrderByEmailAsc(Long companyId);
}
