package com.route.lms.assignment.grading;

import java.math.BigDecimal;
import java.util.List;

/** Final grade = sum of final scores / sum of max scores x 100. */
public final class GradeCalculator {

    /** One assignment of the cohort. finalScore is null if the student sent nothing or it is not graded. */
    public record GradeItem(int maxScore, BigDecimal finalScore) {
    }

    private GradeCalculator() {
    }

    public static BigDecimal calculate(List<GradeItem> items) {
        throw new UnsupportedOperationException("not written yet");
    }
}
