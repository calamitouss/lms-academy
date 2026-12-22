package com.route.lms.progress.service;

import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.progress.dto.LessonProgressResponse;
import com.route.lms.progress.entity.LessonProgress;
import com.route.lms.progress.repository.LessonProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class LessonProgressService {

    private final LessonProgressRepository progressRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final Clock clock;

    /** Idempotent: calling it twice returns the first record and creates nothing new. */
    @Transactional
    public LessonProgressResponse complete(Long enrollmentId, Long lessonId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findWithCohortById(enrollmentId)
                .orElseThrow(() -> BusinessException.notFound("Enrollment", enrollmentId));
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw BusinessException.forbidden("This is not your enrollment");
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ENROLLMENT_NOT_ACTIVE, "This enrollment is not active");
        }
        if (enrollment.getCohort().getStatus() != CohortStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.COHORT_NOT_IN_PROGRESS, "This cohort is not in progress");
        }
        Long courseId = enrollment.getCohort().getCourse().getId();
        Lesson lesson = lessonRepository.findByIdAndCourseId(lessonId, courseId)
                .orElseThrow(() -> BusinessException.notFound("Lesson", lessonId));

        LessonProgress progress = progressRepository.findByEnrollmentIdAndLessonId(enrollmentId, lessonId)
                .orElseGet(() -> progressRepository.save(LessonProgress.builder()
                        .enrollment(enrollment)
                        .lesson(lesson)
                        .completedAt(LocalDateTime.now(clock))
                        .build()));

        int percent = ProgressCalculator.percent(progressRepository.countByEnrollmentId(enrollmentId),
                lessonRepository.countByCourseId(courseId));
        return new LessonProgressResponse(progress.getId(), enrollmentId, lessonId, progress.getCompletedAt(), percent);
    }
}
