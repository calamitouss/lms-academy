package com.route.lms.assignment.controller;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.dto.GradeRequest;
import com.route.lms.assignment.dto.SubmissionRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.service.AssignmentService;
import com.route.lms.assignment.service.SubmissionService;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.security.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;

    @PostMapping("/cohorts/{id}/assignments")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse create(@PathVariable Long id, @Valid @RequestBody AssignmentRequest request,
                                     @AuthenticationPrincipal AuthUser user) {
        return assignmentService.create(id, request, user);
    }

    @PutMapping("/assignments/{id}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public AssignmentResponse update(@PathVariable Long id, @Valid @RequestBody AssignmentRequest request,
                                     @AuthenticationPrincipal AuthUser user) {
        return assignmentService.update(id, request, user);
    }

    @DeleteMapping("/assignments/{id}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        assignmentService.delete(id, user);
    }

    @GetMapping("/cohorts/{id}/assignments")
    public List<AssignmentResponse> list(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return assignmentService.list(id, user);
    }

    @PostMapping("/assignments/{id}/submissions")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse submit(@PathVariable Long id, @Valid @RequestBody SubmissionRequest request,
                                     @AuthenticationPrincipal AuthUser user) {
        return submissionService.submit(id, request.content(), user.id());
    }

    @GetMapping("/cohorts/{id}/submissions/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<SubmissionResponse> mine(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return submissionService.findMine(id, user.id());
    }

    @GetMapping("/assignments/{id}/submissions")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public PageResponse<SubmissionResponse> submissions(@PathVariable Long id,
                                                        @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
                                                        @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
                                                        @AuthenticationPrincipal AuthUser user) {
        return submissionService.list(id, user, page, size);
    }

    @PutMapping("/submissions/{id}/grade")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public SubmissionResponse grade(@PathVariable Long id, @Valid @RequestBody GradeRequest request,
                                    @AuthenticationPrincipal AuthUser user) {
        return submissionService.grade(id, request, user);
    }

    @GetMapping("/submissions/{id}")
    public SubmissionResponse view(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return submissionService.view(id, user);
    }
}
