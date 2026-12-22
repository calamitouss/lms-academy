package com.route.lms.assistant.service;

import com.route.lms.TestSettings;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.assistant.dto.AiFeedbackSummary;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.entity.Course;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiFeedbackServiceTest {

    private final AssignmentRepository assignments = mock(AssignmentRepository.class);
    private final SubmissionRepository submissions = mock(SubmissionRepository.class);
    private final AssistantClient assistant = mock(AssistantClient.class);
    private final AiFeedbackService service =
            new AiFeedbackService(assignments, submissions, assistant, TestSettings.defaults());

    @Test
    void runsAtMostFiveCallsTogetherAndOneFailureStopsNobody() {
        givenAssignmentWithSubmissions(20);
        AtomicInteger running = new AtomicInteger();
        AtomicInteger highest = new AtomicInteger();
        when(assistant.draftFeedback(any(), anyInt(), any())).thenAnswer(call -> {
            highest.accumulateAndGet(running.incrementAndGet(), Math::max);
            try {
                Thread.sleep(50);
                if (call.getArgument(2).equals("work 3")) {
                    throw new BusinessException(ErrorCode.ASSISTANT_UNAVAILABLE, "down");
                }
                return "draft";
            } finally {
                running.decrementAndGet();
            }
        });

        AiFeedbackSummary summary = service.generate(5L, instructor(2L));

        assertThat(summary).isEqualTo(new AiFeedbackSummary(20, 19, 1));
        assertThat(highest).hasValue(5);
        verify(submissions, times(19)).saveDraft(anyLong(), eq("draft"));
        verify(submissions, never()).saveDraft(eq(3L), any());
    }

    @Test
    void otherInstructor_isForbidden() {
        givenAssignmentWithSubmissions(1);
        BusinessException ex = catchThrowableOfType(BusinessException.class,
                () -> service.generate(5L, instructor(99L)));
        assertThat(ex.getCode()).isEqualTo(ErrorCode.FORBIDDEN);
        verify(assistant, never()).draftFeedback(any(), anyInt(), any());
    }

    private void givenAssignmentWithSubmissions(int count) {
        Course course = Course.builder().instructor(User.builder().id(2L).build()).build();
        Assignment assignment = Assignment.builder().id(5L).description("Build an API").maxScore(100)
                .cohort(Cohort.builder().course(course).build()).build();
        List<Submission> ungraded = LongStream.rangeClosed(1, count)
                .mapToObj(id -> Submission.builder().id(id).content("work " + id).build()).toList();
        when(assignments.findWithCourseById(5L)).thenReturn(Optional.of(assignment));
        when(submissions.findByAssignmentIdAndStatus(5L, SubmissionStatus.SUBMITTED)).thenReturn(ungraded);
        when(submissions.saveDraft(anyLong(), any())).thenReturn(1);
    }

    private static AuthUser instructor(Long id) {
        return new AuthUser(id, "i@test.com", Role.INSTRUCTOR);
    }
}
