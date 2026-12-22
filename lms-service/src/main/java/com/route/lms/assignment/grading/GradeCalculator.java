package com.route.lms.assignment.grading;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** Final grade = sum of final scores / sum of max scores x 100. */
public final class GradeCalculator {

    /** One assignment of the cohort. finalScore is null if the student sent nothing or it is not graded. */
    public record GradeItem(int maxScore, BigDecimal finalScore) {
    }

    private GradeCalculator() {
    }

    public static BigDecimal calculate(List<GradeItem> items) {
        BigDecimal scores = items.stream()
                .map(GradeItem::finalScore)
                .filter(Objects::nonNull)          // nothing sent or not graded = 0
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int maxScores = items.stream().mapToInt(GradeItem::maxScore).sum();
        if (maxScores == 0) {
            return BigDecimal.ZERO.setScale(2);    // no assignments: avoid dividing by zero
        }
        // Multiply first and round only once, at the end
        return scores.multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(maxScores), 2, RoundingMode.HALF_UP);
    }
}
