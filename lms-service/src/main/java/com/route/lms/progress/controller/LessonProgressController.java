package com.route.lms.progress.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.progress.dto.LessonProgressResponse;
import com.route.lms.progress.service.LessonProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
public class LessonProgressController {

    private final LessonProgressService progressService;

    @PostMapping("/{id}/lessons/{lessonId}/complete")
    @PreAuthorize("hasRole('STUDENT')")
    public LessonProgressResponse complete(@PathVariable Long id, @PathVariable Long lessonId,
                                           @AuthenticationPrincipal AuthUser user) {
        return progressService.complete(id, lessonId, user.id());
    }
}
