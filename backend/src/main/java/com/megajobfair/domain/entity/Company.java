package com.megajobfair.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "companies")
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Must match the company option in the Google Form exactly. */
    @Column(nullable = false, unique = true, length = 150)
    private String name;

    /** Starts absent; marked present by the admin on job fair day. Absent companies can be replaced. */
    @Column(nullable = false)
    private boolean absent = true;

    /** The qualifications this company accepts (eligibility). */
    @ManyToMany
    @JoinTable(name = "company_courses",
            joinColumns = @JoinColumn(name = "company_id"),
            inverseJoinColumns = @JoinColumn(name = "course_id"))
    private Set<Course> courses = new HashSet<>();

    public boolean accepts(Course course) {
        return course != null && courses.stream().anyMatch(c -> c.getId().equals(course.getId()));
    }

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isAbsent() { return absent; }
    public void setAbsent(boolean absent) { this.absent = absent; }

    public Set<Course> getCourses() { return courses; }
    public void setCourses(Set<Course> courses) { this.courses = courses; }
}
