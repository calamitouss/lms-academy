package com.route.lms.enrollment.controller;

import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.dto.MyEnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntryResponse;
import com.route.lms.enrollment.service.EnrollmentService;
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
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping("/cohorts/{id}/enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enroll(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return enrollmentService.enroll(id, user.id());
    }

    @DeleteMapping("/enrollments/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        enrollmentService.withdraw(id, user.id());
    }

    @GetMapping("/enrollments/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<MyEnrollmentResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return enrollmentService.findMine(user.id());
    }

    /** Under /admin, but the instructor of the course may use it too. */
    @GetMapping("/admin/cohorts/{id}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public PageResponse<RosterEntryResponse> roster(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                                    @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
                                                    @AuthenticationPrincipal AuthUser user) {
        return enrollmentService.roster(id, user, page, size);
    }
}
