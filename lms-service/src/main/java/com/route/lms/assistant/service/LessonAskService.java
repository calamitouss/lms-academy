package com.route.lms.assistant.service;

import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.assistant.dto.AskResponse;
import com.route.lms.assistant.ratelimit.QuestionRateLimiter;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** No @Transactional here: a database connection must not stay busy while we wait up to 20 seconds for the AI. */
@Service
@RequiredArgsConstructor
public class LessonAskService {

    private final LessonRepository lessonRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final QuestionRateLimiter rateLimiter;
    private final AssistantClient assistantClient;

    public AskResponse ask(Long lessonId, String question, Long studentId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> BusinessException.notFound("Lesson", lessonId));
        if (!enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                studentId, lesson.getCourse().getId(), EnrollmentStatus.ACTIVE)) {
            throw new BusinessException(ErrorCode.NOT_ENROLLED, "You need an active enrollment in this course");
        }
        if (!rateLimiter.tryAcquire(studentId)) {
            throw new BusinessException(ErrorCode.RATE_LIMIT_EXCEEDED,
                    "You reached the limit of questions per hour, please try again later");
        }
        String answer = assistantClient.answerQuestion(lesson.getTitle(), lesson.getContent(), question);
        return new AskResponse(lessonId, question, answer);
    }
}
