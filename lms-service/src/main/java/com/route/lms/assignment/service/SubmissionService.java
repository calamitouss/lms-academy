package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.GradeRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;
import com.route.lms.assignment.policy.LatePolicyFactory;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final LatePolicyFactory latePolicies;
    private final Clock clock;

    @Transactional
    public SubmissionResponse submit(Long assignmentId, String content, Long studentId) {
        Assignment assignment = assignmentRepository.findWithCourseById(assignmentId)
                .orElseThrow(() -> BusinessException.notFound("Assignment", assignmentId));
        if (!enrollmentRepository.existsByStudentIdAndCohortIdAndStatus(
                studentId, assignment.getCohort().getId(), EnrollmentStatus.ACTIVE)) {
            throw new BusinessException(ErrorCode.NOT_ENROLLED, "You need an active enrollment in this cohort");
        }
        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, studentId)) {
            throw new BusinessException(ErrorCode.ALREADY_SUBMITTED, "You already submitted this assignment");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        boolean late = latePolicies.forPolicy(assignment.getLatePolicy()).acceptAndCheckLate(assignment, now);

        return SubmissionResponse.forStudent(submissionRepository.save(Submission.builder()
                .assignment(assignment)
                .student(userRepository.findById(studentId).orElseThrow())
                .content(content)
                .submittedAt(now)
                .late(late)
                .status(SubmissionStatus.SUBMITTED)
                .build()));
    }

    @Transactional
    public SubmissionResponse grade(Long id, GradeRequest request, AuthUser user) {
        Submission submission = find(id);
        Assignment assignment = submission.getAssignment();
        if (!assignment.getCohort().getCourse().isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can grade");
        }
        if (assignment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.COHORT_COMPLETED, "Grades are final after the cohort is closed");
        }
        if (request.score().compareTo(BigDecimal.valueOf(assignment.getMaxScore())) > 0) {
            throw BusinessException.invalidField("score", "must not be greater than " + assignment.getMaxScore());
        }
        submission.setScore(request.score());
        submission.setFinalScore(latePolicies.forPolicy(assignment.getLatePolicy())
                .finalScore(assignment, request.score(), submission.isLate()));
        submission.setFeedback(request.feedback());
        submission.setStatus(SubmissionStatus.GRADED);
        return SubmissionResponse.forStaff(submission);
    }

    // 404 instead of 403, so nobody can find out which ids exist
    @Transactional(readOnly = true)
    public SubmissionResponse view(Long id, AuthUser user) {
        Submission submission = find(id);
        if (user.isAdmin() || submission.getAssignment().getCohort().getCourse().isTaughtBy(user.id())) {
            return SubmissionResponse.forStaff(submission);
        }
        if (submission.getStudent().getId().equals(user.id())) {
            return SubmissionResponse.forStudent(submission);
        }
        throw BusinessException.notFound("Submission", id);
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> findMine(Long cohortId, Long studentId) {
        return submissionRepository.findByAssignmentCohortIdAndStudentId(cohortId, studentId).stream()
                .map(SubmissionResponse::forStudent).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<SubmissionResponse> list(Long assignmentId, AuthUser user, int page, int size) {
        Assignment assignment = assignmentRepository.findWithCourseById(assignmentId)
                .orElseThrow(() -> BusinessException.notFound("Assignment", assignmentId));
        if (!assignment.getCohort().getCourse().isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can see its submissions");
        }
        return PageResponse.of(submissionRepository.findByAssignmentId(assignmentId,
                PageRequest.of(page, size, Sort.by("id"))), SubmissionResponse::forStaff);
    }

    private Submission find(Long id) {
        return submissionRepository.findWithCourseById(id)
                .orElseThrow(() -> BusinessException.notFound("Submission", id));
    }
}
