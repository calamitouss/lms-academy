package com.route.lms.course.repository;

import com.route.lms.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    Optional<Course> findByTitle(String title);

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);

    // one query instead of five
    @EntityGraph(attributePaths = {"instructor", "prerequisite", "tags", "lessons"})
    @Query("select c from Course c where c.id = :id")
    Optional<Course> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = "instructor")
    List<Course> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "instructor")
    List<Course> findByInstructorIdOrderByCreatedAtDesc(Long instructorId);

    @Override
    @EntityGraph(attributePaths = "instructor")
    Page<Course> findAll(Specification<Course> filter, Pageable pageable);
}
