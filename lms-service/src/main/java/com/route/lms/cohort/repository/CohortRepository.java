package com.route.lms.cohort.repository;

import com.route.lms.cohort.entity.Cohort;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CohortRepository extends JpaRepository<Cohort, Long> {

    @EntityGraph(attributePaths = "course")
    Optional<Cohort> findWithCourseById(Long id);

    // locks the row, so two students cannot take the last seat
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cohort c where c.id = :id")
    Optional<Cohort> findForEnrollment(Long id);

    @EntityGraph(attributePaths = "course")
    List<Cohort> findAllByOrderByStartDateDesc();

    @EntityGraph(attributePaths = "course")
    List<Cohort> findByCourseIdOrderByStartDate(Long courseId);
}
