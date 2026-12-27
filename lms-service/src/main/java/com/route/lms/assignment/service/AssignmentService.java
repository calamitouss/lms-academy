package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final Clock clock;

    @Transactional
    public AssignmentResponse create(Long cohortId, AssignmentRequest request, AuthUser user) {
        Cohort cohort = findCohort(cohortId);
        requireTeacher(cohort, user);
        requireFuture(request.dueAt());
        return AssignmentResponse.from(assignmentRepository.save(Assignment.builder()
                .cohort(cohort)
                .title(request.title())
                .description(request.description())
                .maxScore(request.maxScore())
                .dueAt(request.dueAt())
                .latePolicy(request.latePolicy())
                .penaltyPercent(penaltyOf(request))
                .build()));
    }

    @Transactional
    public AssignmentResponse update(Long id, AssignmentRequest request, AuthUser user) {
        Assignment assignment = findUnanswered(id, user);
        requireFuture(request.dueAt());
        assignment.setTitle(request.title());
        assignment.setDescription(request.description());
        assignment.setMaxScore(request.maxScore());
        assignment.setDueAt(request.dueAt());
        assignment.setLatePolicy(request.latePolicy());
        assignment.setPenaltyPercent(penaltyOf(request));
        return AssignmentResponse.from(assignment);
    }

    @Transactional
    public void delete(Long id, AuthUser user) {
        assignmentRepository.delete(findUnanswered(id, user));
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> list(Long cohortId, AuthUser user) {
        Cohort cohort = findCohort(cohortId);
        boolean allowed = user.isAdmin() || cohort.getCourse().isTaughtBy(user.id())
                || enrollmentRepository.existsByStudentIdAndCohortIdAndStatusNot(
                        user.id(), cohortId, EnrollmentStatus.WITHDRAWN);
        if (!allowed) {
            throw BusinessException.forbidden("You are not part of this cohort");
        }
        return assignmentRepository.findByCohortIdOrderByDueAt(cohortId).stream().map(AssignmentResponse::from).toList();
    }

    private Assignment findUnanswered(Long id, AuthUser user) {
        Assignment assignment = assignmentRepository.findWithCourseById(id)
                .orElseThrow(() -> BusinessException.notFound("Assignment", id));
        requireTeacher(assignment.getCohort(), user);
        if (submissionRepository.existsByAssignmentId(id)) {
            throw new BusinessException(ErrorCode.ASSIGNMENT_HAS_ANSWERS, "A student has already answered this assignment");
        }
        return assignment;
    }

    private static void requireTeacher(Cohort cohort, AuthUser user) {
        if (!cohort.getCourse().isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can change its assignments");
        }
        if (cohort.getStatus() == CohortStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.COHORT_COMPLETED, "This cohort is already completed");
        }
    }

    private void requireFuture(LocalDateTime dueAt) {
        if (!dueAt.isAfter(LocalDateTime.now(clock))) {
            throw BusinessException.invalidField("dueAt", "must be in the future");
        }
    }

    private static Integer penaltyOf(AssignmentRequest request) {
        return request.latePolicy() == LatePolicy.FIXED_PENALTY ? request.penaltyPercent() : null;
    }

    private Cohort findCohort(Long id) {
        return cohortRepository.findWithCourseById(id).orElseThrow(() -> BusinessException.notFound("Cohort", id));
    }
}
