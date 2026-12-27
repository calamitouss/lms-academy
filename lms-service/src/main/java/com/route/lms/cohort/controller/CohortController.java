package com.route.lms.cohort.controller;

import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.dto.CohortStatusRequest;
import com.route.lms.cohort.service.CohortService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CohortController {

    private final CohortService cohortService;

    @PostMapping("/admin/cohorts")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CohortResponse open(@Valid @RequestBody CohortRequest request) {
        return cohortService.open(request);
    }

    @GetMapping("/admin/cohorts")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CohortResponse> listAll() {
        return cohortService.listAll();
    }

    @PatchMapping("/admin/cohorts/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public CohortResponse changeStatus(@PathVariable Long id, @Valid @RequestBody CohortStatusRequest request) {
        return cohortService.changeStatus(id, request.status());
    }

    @GetMapping("/courses/{id}/cohorts")
    public List<CohortResponse> listByCourse(@PathVariable Long id) {
        return cohortService.listByCourse(id);
    }
}
