package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.repository.AssignmentRepository;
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

import java.util.List;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Transactional
    public AssignmentResponse create(Long cohortId, AssignmentRequest request, AuthUser user) {
        Cohort cohort = findCohort(cohortId);
        if (!cohort.getCourse().isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can create assignments");
        }
        if (cohort.getStatus() == CohortStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.COHORT_COMPLETED, "This cohort is already completed");
        }
        boolean penalty = request.latePolicy() == LatePolicy.FIXED_PENALTY;
        return AssignmentResponse.from(assignmentRepository.save(Assignment.builder()
                .cohort(cohort)
                .title(request.title())
                .description(request.description())
                .maxScore(request.maxScore())
                .dueAt(request.dueAt())
                .latePolicy(request.latePolicy())
                .penaltyPercent(penalty ? request.penaltyPercent() : null)
                .build()));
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

    private Cohort findCohort(Long id) {
        return cohortRepository.findWithCourseById(id).orElseThrow(() -> BusinessException.notFound("Cohort", id));
    }
}
