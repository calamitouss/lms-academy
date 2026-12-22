package com.route.lms.assistant.controller;

import com.route.lms.assistant.dto.AiFeedbackSummary;
import com.route.lms.assistant.dto.AskRequest;
import com.route.lms.assistant.dto.AskResponse;
import com.route.lms.assistant.service.AiFeedbackService;
import com.route.lms.assistant.service.LessonAskService;
import com.route.lms.common.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AssistantController {

    private final LessonAskService askService;
    private final AiFeedbackService feedbackService;

    @PostMapping("/lessons/{id}/ask")
    @PreAuthorize("hasRole('STUDENT')")
    public AskResponse ask(@PathVariable Long id, @Valid @RequestBody AskRequest request,
                           @AuthenticationPrincipal AuthUser user) {
        return askService.ask(id, request.question(), user.id());
    }

    @PostMapping("/assignments/{id}/ai-feedback")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public AiFeedbackSummary draftFeedback(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return feedbackService.generate(id, user);
    }
}
