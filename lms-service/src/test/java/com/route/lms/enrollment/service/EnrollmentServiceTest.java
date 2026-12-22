package com.route.lms.enrollment.service;

import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmed;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.progress.repository.LessonProgressRepository;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * One test per rule, plus the success case.
 * Each rule test also breaks every LATER rule, which proves the order of the checks.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnrollmentServiceTest {

    private static final long STUDENT = 1, COHORT = 7, COURSE = 3, PREREQUISITE = 2;

    @Mock EnrollmentRepository enrollmentRepository;
    @Mock CohortRepository cohortRepository;
    @Mock UserRepository userRepository;
    @Mock LessonRepository lessonRepository;
    @Mock LessonProgressRepository progressRepository;
    @Mock CertificateRepository certificateRepository;
    @Mock ApplicationEventPublisher events;

    private EnrollmentService service;
    private Cohort cohort;

    @BeforeEach
    void everyRulePasses() {
        service = new EnrollmentService(enrollmentRepository, cohortRepository, userRepository, lessonRepository,
                progressRepository, certificateRepository, events, Clock.systemUTC());
        Course prerequisite = Course.builder().id(PREREQUISITE).title("Java Basics").build();
        Course course = Course.builder().id(COURSE).title("Spring Boot").prerequisite(prerequisite).build();
        cohort = Cohort.builder().id(COHORT).name("Feb 2027").course(course).capacity(2).status(CohortStatus.OPEN).build();

        when(cohortRepository.findWithCourseById(COHORT)).thenReturn(Optional.of(cohort));
        when(userRepository.findById(STUDENT))
                .thenReturn(Optional.of(User.builder().id(STUDENT).fullName("Mona Adel").build()));
        when(enrollmentRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        alreadyEnrolled(false);
        passedPrerequisite(true);
        activeStudents(1);
    }

    @Test
    void rule1_cohortMustBeOpen() {
        cohort.setStatus(CohortStatus.IN_PROGRESS);
        alreadyEnrolled(true);
        passedPrerequisite(false);
        activeStudents(2);
        assertRejectedWith(ErrorCode.COHORT_NOT_OPEN);
    }

    @Test
    void rule2_studentMustNotBeEnrolledAlready() {
        alreadyEnrolled(true);
        passedPrerequisite(false);
        activeStudents(2);
        assertRejectedWith(ErrorCode.ALREADY_ENROLLED);
    }

    @Test
    void rule3_prerequisiteMustBePassed() {
        passedPrerequisite(false);
        activeStudents(2);
        assertRejectedWith(ErrorCode.PREREQUISITE_NOT_MET);
    }

    @Test
    void rule4_cohortMustHaveAFreeSeat() {
        activeStudents(2);
        assertRejectedWith(ErrorCode.COHORT_FULL);
    }

    @Test
    void success_savesTheEnrollmentAndPublishesTheEvent() {
        EnrollmentResponse response = service.enroll(COHORT, STUDENT);

        assertThat(response.status()).isEqualTo(EnrollmentStatus.ACTIVE);
        verify(enrollmentRepository).save(any(Enrollment.class));
        verify(events).publishEvent(any(EnrollmentConfirmed.class));
    }

    private void assertRejectedWith(ErrorCode expected) {
        BusinessException ex = catchThrowableOfType(BusinessException.class, () -> service.enroll(COHORT, STUDENT));
        assertThat(ex.getCode()).isEqualTo(expected);
        verify(enrollmentRepository, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    private void alreadyEnrolled(boolean value) {
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT, COHORT)).thenReturn(value);
    }

    private void passedPrerequisite(boolean value) {
        when(enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                STUDENT, PREREQUISITE, EnrollmentStatus.PASSED)).thenReturn(value);
    }

    private void activeStudents(long count) {
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT, EnrollmentStatus.ACTIVE)).thenReturn(count);
    }
}
