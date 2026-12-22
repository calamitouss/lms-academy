package com.route.lms.course.controller;

import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseSummaryResponse;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.service.CourseService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDetailsResponse create(@Valid @RequestBody CourseRequest request,
                                        @AuthenticationPrincipal AuthUser user) {
        return courseService.create(request, user);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseDetailsResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest request,
                                        @AuthenticationPrincipal AuthUser user) {
        return courseService.update(id, request, user);
    }

    @PostMapping("/{id}/lessons")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonResponse addLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest request,
                                    @AuthenticationPrincipal AuthUser user) {
        return courseService.addLesson(id, request, user);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseDetailsResponse publish(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.publish(id, user);
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseDetailsResponse archive(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.archive(id, user);
    }

    @GetMapping
    public PageResponse<CourseSummaryResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CourseLevel level,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
            @RequestParam(defaultValue = "newest") @Pattern(regexp = "title|newest", message = "must be title or newest")
            String sort) {
        return courseService.search(q, level, tag, page, size, sort);
    }

    @GetMapping("/{id}")
    public CourseDetailsResponse details(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.getDetails(id, user);
    }
}
