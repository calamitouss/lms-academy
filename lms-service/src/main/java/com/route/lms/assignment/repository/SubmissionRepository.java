package com.route.lms.assignment.repository;

import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByAssignmentId(Long assignmentId);

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    @EntityGraph(attributePaths = {"student", "assignment", "assignment.cohort", "assignment.cohort.course"})
    Optional<Submission> findWithCourseById(Long id);

    @EntityGraph(attributePaths = {"student", "assignment"})
    Page<Submission> findByAssignmentId(Long assignmentId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "assignment"})
    List<Submission> findByAssignmentCohortIdAndStudentId(Long cohortId, Long studentId);

    List<Submission> findByAssignmentIdAndStatus(Long assignmentId, SubmissionStatus status);

    // without the long texts
    @Query("""
            select new com.route.lms.assignment.repository.SubmissionRepository$StudentScore(
                s.student.id, s.assignment.id, s.finalScore)
            from Submission s where s.assignment.cohort.id = :cohortId and s.finalScore is not null""")
    List<StudentScore> findScoresByCohortId(Long cohortId);

    // does nothing if it was graded in the meantime
    @Modifying
    @Transactional
    @Query("""
            update Submission s set s.aiFeedbackDraft = :draft
            where s.id = :id and s.status = com.route.lms.assignment.entity.SubmissionStatus.SUBMITTED""")
    int saveDraft(Long id, String draft);

    record StudentScore(Long studentId, Long assignmentId, BigDecimal finalScore) {
    }
}
