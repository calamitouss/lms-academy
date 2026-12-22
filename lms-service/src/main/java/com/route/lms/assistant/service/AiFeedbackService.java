package com.route.lms.assistant.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.assistant.dto.AiFeedbackSummary;
import com.route.lms.common.config.AppProperties;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

/** Writes AI feedback drafts for all ungraded submissions of an assignment, several at the same time. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiFeedbackService {

    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final AssistantClient assistantClient;
    private final AppProperties properties;

    public AiFeedbackSummary generate(Long assignmentId, AuthUser user) {
        Assignment assignment = assignmentRepository.findWithCourseById(assignmentId)
                .orElseThrow(() -> BusinessException.notFound("Assignment", assignmentId));
        if (!assignment.getCohort().getCourse().isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can use AI feedback");
        }
        List<Submission> ungraded =
                submissionRepository.findByAssignmentIdAndStatus(assignmentId, SubmissionStatus.SUBMITTED);

        // One cheap virtual thread per submission, but only 5 of them may call the AI at the same time
        Semaphore permits = new Semaphore(properties.assistant().maxParallelCalls());
        List<Future<Boolean>> results;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            results = ungraded.stream()
                    .map(submission -> executor.submit(() -> createDraft(assignment, submission, permits)))
                    .toList();
        } // closing the executor waits until every task is finished

        int succeeded = (int) results.stream().filter(AiFeedbackService::isSuccess).count();
        return new AiFeedbackSummary(ungraded.size(), succeeded, ungraded.size() - succeeded);
    }

    private boolean createDraft(Assignment assignment, Submission submission, Semaphore permits)
            throws InterruptedException {
        String draft;
        permits.acquire();
        try {
            // AssistantClient has a timeout, so a permit is never kept forever
            draft = assistantClient.draftFeedback(
                    assignment.getDescription(), assignment.getMaxScore(), submission.getContent());
        } finally {
            permits.release();
        }
        return submissionRepository.saveDraft(submission.getId(), draft) == 1;
    }

    /** A task that failed only counts as failed. It never stops the other ones. */
    private static boolean isSuccess(Future<Boolean> result) {
        try {
            return result.get();
        } catch (ExecutionException e) {
            log.warn("One AI feedback draft failed: {}", e.getCause().getMessage());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
