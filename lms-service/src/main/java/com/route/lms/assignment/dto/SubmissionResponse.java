package com.route.lms.assignment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SubmissionResponse(
        Long id, Long assignmentId, Long studentId, String studentName, String content,
        LocalDateTime submittedAt, boolean late, SubmissionStatus status,
        BigDecimal score, BigDecimal finalScore, String feedback,
        @JsonInclude(JsonInclude.Include.NON_NULL) String aiFeedbackDraft) {

    /** The AI draft is a help for the instructor, so students never receive it. */
    public static SubmissionResponse forStudent(Submission s) {
        return create(s, null);
    }

    public static SubmissionResponse forStaff(Submission s) {
        return create(s, s.getAiFeedbackDraft());
    }

    private static SubmissionResponse create(Submission s, String draft) {
        return new SubmissionResponse(s.getId(), s.getAssignment().getId(), s.getStudent().getId(),
                s.getStudent().getFullName(), s.getContent(), s.getSubmittedAt(), s.isLate(), s.getStatus(),
                s.getScore(), s.getFinalScore(), s.getFeedback(), draft);
    }
}
