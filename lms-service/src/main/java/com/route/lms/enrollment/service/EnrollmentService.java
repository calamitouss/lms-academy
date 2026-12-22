package com.route.lms.enrollment.service;

import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.certificate.repository.CertificateRepository.CodeOfEnrollment;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.course.repository.LessonRepository.IdCount;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.dto.MyEnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntryResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmed;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.progress.repository.LessonProgressRepository;
import com.route.lms.progress.service.ProgressCalculator;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CohortRepository cohortRepository;
    private final UserRepository userRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository progressRepository;
    private final CertificateRepository certificateRepository;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /** The four rules are checked in this order and the first one that fails stops the enrollment. */
    @Transactional
    public EnrollmentResponse enroll(Long cohortId, Long studentId) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> BusinessException.notFound("Cohort", cohortId));

        // 1. The cohort is open
        if (cohort.getStatus() != CohortStatus.OPEN) {
            throw new BusinessException(ErrorCode.COHORT_NOT_OPEN, "This cohort is not open for enrollment");
        }
        // 2. Not enrolled yet
        if (enrollmentRepository.existsByStudentIdAndCohortId(studentId, cohortId)) {
            throw new BusinessException(ErrorCode.ALREADY_ENROLLED, "You already have an enrollment in this cohort");
        }
        // 3. The prerequisite course is passed
        Course prerequisite = cohort.getCourse().getPrerequisite();
        if (prerequisite != null && !enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                studentId, prerequisite.getId(), EnrollmentStatus.PASSED)) {
            throw new BusinessException(ErrorCode.PREREQUISITE_NOT_MET,
                    "You must pass \"" + prerequisite.getTitle() + "\" first");
        }
        // 4. There is a free seat
        if (enrollmentRepository.countByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE) >= cohort.getCapacity()) {
            throw new BusinessException(ErrorCode.COHORT_FULL, "This cohort has no free seats");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> BusinessException.notFound("User", studentId));
        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder()
                .student(student)
                .cohort(cohort)
                .status(EnrollmentStatus.ACTIVE)
                .enrolledAt(LocalDateTime.now(clock))
                .build());
        events.publishEvent(new EnrollmentConfirmed(enrollment.getId(), student.getFullName(), cohort.getName()));
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void withdraw(Long enrollmentId, Long studentId) {
        Enrollment enrollment = findOwn(enrollmentId, studentId);
        if (enrollment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.COHORT_COMPLETED, "You cannot withdraw from a completed cohort");
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ENROLLMENT_NOT_ACTIVE, "This enrollment is not active");
        }
        // A WITHDRAWN enrollment is not counted any more, so the seat is free again
        enrollment.setStatus(EnrollmentStatus.WITHDRAWN);
    }

    /** Four queries in total, no matter how many enrollments the student has. */
    @Transactional(readOnly = true)
    public List<MyEnrollmentResponse> findMine(Long studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdOrderByEnrolledAtDesc(studentId);
        if (enrollments.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> lessonsPerCourse = toMap(lessonRepository.countByCourseIds(
                enrollments.stream().map(e -> e.getCohort().getCourse().getId()).distinct().toList()));
        Map<Long, Long> completedPerEnrollment = toMap(progressRepository.countByStudentId(studentId));
        Map<Long, String> certificateCodes = certificateRepository.findCodesByStudentId(studentId).stream()
                .collect(Collectors.toMap(CodeOfEnrollment::getEnrollmentId, CodeOfEnrollment::getCode));

        return enrollments.stream().map(e -> {
            Cohort cohort = e.getCohort();
            int percent = ProgressCalculator.percent(
                    completedPerEnrollment.getOrDefault(e.getId(), 0L),
                    lessonsPerCourse.getOrDefault(cohort.getCourse().getId(), 0L));
            return new MyEnrollmentResponse(e.getId(), cohort.getId(), cohort.getCourse().getTitle(),
                    cohort.getName(), e.getStatus(), percent, e.getFinalGrade(), certificateCodes.get(e.getId()));
        }).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<RosterEntryResponse> roster(Long cohortId, AuthUser user, int page, int size) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> BusinessException.notFound("Cohort", cohortId));
        if (!user.isAdmin() && !cohort.getCourse().isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can see its students");
        }
        return PageResponse.of(enrollmentRepository.findByCohortId(cohortId,
                PageRequest.of(page, size, Sort.by("id"))), RosterEntryResponse::from);
    }

    private Enrollment findOwn(Long enrollmentId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findWithCohortById(enrollmentId)
                .orElseThrow(() -> BusinessException.notFound("Enrollment", enrollmentId));
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw BusinessException.forbidden("This is not your enrollment");
        }
        return enrollment;
    }

    private static Map<Long, Long> toMap(List<IdCount> counts) {
        return counts.stream().collect(Collectors.toMap(IdCount::getId, IdCount::getTotal));
    }
}
