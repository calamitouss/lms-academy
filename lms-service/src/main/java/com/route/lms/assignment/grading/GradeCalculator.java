package com.route.lms.assignment.grading;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public final class GradeCalculator {

    public record GradeItem(int maxScore, BigDecimal finalScore) {
    }

    private GradeCalculator() {
    }

    public static BigDecimal calculate(List<GradeItem> items) {
        BigDecimal scores = items.stream()
                .map(GradeItem::finalScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int maxScores = items.stream().mapToInt(GradeItem::maxScore).sum();
        if (maxScores == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        // round only once, at the end
        return scores.multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(maxScores), 2, RoundingMode.HALF_UP);
    }
}
