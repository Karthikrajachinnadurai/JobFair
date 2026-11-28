package com.megajobfair.domain.repository;

import com.megajobfair.domain.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findAllByOrderByIdAsc();

    Optional<Course> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
