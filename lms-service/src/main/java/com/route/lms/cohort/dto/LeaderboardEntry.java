package com.route.lms.cohort.dto;

import java.math.BigDecimal;

public record LeaderboardEntry(int rank, Long studentId, String studentName, BigDecimal finalGrade) {
}
