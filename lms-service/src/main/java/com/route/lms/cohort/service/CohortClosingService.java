package com.route.lms.cohort.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.grading.GradeCalculator;
import com.route.lms.assignment.grading.GradeCalculator.GradeItem;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.assignment.repository.SubmissionRepository.StudentScore;
import com.route.lms.certificate.service.CertificateService;
import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CohortClosingService {

    private static final BigDecimal PASS_GRADE = BigDecimal.valueOf(60);

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final CertificateService certificateService;

    /** One transaction: if anything fails for one student, nothing is saved for anybody. */
    @Transactional
    public CloseCohortResponse close(Long cohortId) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> BusinessException.notFound("Cohort", cohortId));
        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.COHORT_NOT_IN_PROGRESS, "Only a cohort IN_PROGRESS can be closed");
        }
        List<Enrollment> enrollments = enrollmentRepository.findByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE);
        List<Assignment> assignments = assignmentRepository.findByCohortIdOrderByDueAt(cohortId);
        // student id -> (assignment id -> final score)
        Map<Long, Map<Long, BigDecimal>> scores = submissionRepository.findScoresByCohortId(cohortId).stream()
                .collect(Collectors.groupingBy(StudentScore::studentId,
                        Collectors.toMap(StudentScore::assignmentId, StudentScore::finalScore)));

        int passed = 0;
        for (Enrollment enrollment : enrollments) {
            Map<Long, BigDecimal> own = scores.getOrDefault(enrollment.getStudent().getId(), Map.of());
            BigDecimal grade = GradeCalculator.calculate(assignments.stream()
                    .map(a -> new GradeItem(a.getMaxScore(), own.get(a.getId())))
                    .toList());
            enrollment.setFinalGrade(grade);
            if (grade.compareTo(PASS_GRADE) >= 0) {
                enrollment.setStatus(EnrollmentStatus.PASSED);
                certificateService.issue(enrollment);
                passed++;
            } else {
                enrollment.setStatus(EnrollmentStatus.FAILED);
            }
        }
        cohort.setStatus(CohortStatus.COMPLETED);
        return new CloseCohortResponse(cohortId, cohort.getStatus(), passed, enrollments.size() - passed);
    }
}
