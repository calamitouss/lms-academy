package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCohortId(Long studentId, Long cohortId);

    boolean existsByStudentIdAndCohortIdAndStatus(Long studentId, Long cohortId, EnrollmentStatus status);

    boolean existsByStudentIdAndCohortIdAndStatusNot(Long studentId, Long cohortId, EnrollmentStatus status);

    /** Has this student an enrollment with this status in ANY cohort of the course? */
    boolean existsByStudentIdAndCohortCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"cohort", "cohort.course"})
    Optional<Enrollment> findWithCohortById(Long id);

    @EntityGraph(attributePaths = {"cohort", "cohort.course"})
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);

    @EntityGraph(attributePaths = "student")
    Page<Enrollment> findByCohortId(Long cohortId, Pageable pageable);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCohortIdAndStatusNotAndFinalGradeNotNull(Long cohortId, EnrollmentStatus status);
}
