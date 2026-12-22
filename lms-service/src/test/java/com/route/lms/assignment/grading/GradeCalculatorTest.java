package com.route.lms.assignment.grading;

import com.route.lms.assignment.grading.GradeCalculator.GradeItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Written before GradeCalculator (TDD). isEqualTo on BigDecimal also checks the two decimal places. */
class GradeCalculatorTest {

    @Test
    void noSubmissions_isZero() {
        assertGrade("0.00", item(100, null), item(50, null));
    }

    @Test
    void fullMarks_is100() {
        assertGrade("100.00", item(100, "100"), item(50, "50"));
    }

    @Test
    void lateSubmission_usesTheScoreAfterThePenalty() {
        // 80 with a 10% penalty was saved as finalScore 72
        assertGrade("72.00", item(100, "72.00"));
    }

    @Test
    void missingSubmission_countsAsZero() {
        assertGrade("48.00", item(100, "72.00"), item(50, null));
    }

    @Test
    void assignmentsAreWeightedByMaxScore() {
        assertGrade("78.00", item(100, "72"), item(50, "45"));
    }

    @Test
    void roundsDown() {
        assertGrade("33.33", item(3, "1"));
    }

    @Test
    void roundsUp() {
        assertGrade("66.67", item(3, "2"));
    }

    @Test
    void roundsHalfUp() {
        // 1 / 800 x 100 = 0.125 exactly. HALF_UP gives 0.13, HALF_EVEN would give 0.12
        assertGrade("0.13", item(800, "1"));
    }

    @Test
    void cohortWithoutAssignments_isZero() {
        assertGrade("0.00");
    }

    private static void assertGrade(String expected, GradeItem... items) {
        assertThat(GradeCalculator.calculate(List.of(items))).isEqualTo(new BigDecimal(expected));
    }

    private static GradeItem item(int maxScore, String finalScore) {
        return new GradeItem(maxScore, finalScore == null ? null : new BigDecimal(finalScore));
    }
}
