package com.route.lms.report.controller;

import com.route.lms.report.dao.CohortReportDao;
import com.route.lms.report.dto.CohortReportRow;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reports")
@RequiredArgsConstructor
public class ReportController {

    private final CohortReportDao reportDao;

    @GetMapping("/cohorts")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CohortReportRow> cohorts(@RequestParam(defaultValue = "0") @Min(0) int minEnrollments) {
        return reportDao.findCohorts(minEnrollments);
    }
}
