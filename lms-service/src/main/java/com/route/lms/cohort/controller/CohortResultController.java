package com.route.lms.cohort.controller;

import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.dto.LeaderboardEntry;
import com.route.lms.cohort.service.CohortClosingService;
import com.route.lms.cohort.service.LeaderboardService;
import com.route.lms.common.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The end of a cohort: closing it and the results. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CohortResultController {

    private final CohortClosingService closingService;
    private final LeaderboardService leaderboardService;

    @PostMapping("/admin/cohorts/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    public CloseCohortResponse close(@PathVariable Long id) {
        return closingService.close(id);
    }

    @GetMapping("/cohorts/{id}/leaderboard")
    public List<LeaderboardEntry> leaderboard(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return leaderboardService.top(id, user);
    }
}
