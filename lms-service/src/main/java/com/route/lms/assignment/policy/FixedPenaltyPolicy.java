package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Component
@Qualifier("FIXED_PENALTY")
public class FixedPenaltyPolicy implements LatePolicyStrategy {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public boolean acceptAndCheckLate(Assignment assignment, LocalDateTime submittedAt) {
        return submittedAt.isAfter(assignment.getDueAt());
    }

    /** Example: score 80 with a 10% penalty = 80 x 90 / 100 = 72.00 */
    @Override
    public BigDecimal finalScore(Assignment assignment, BigDecimal score, boolean late) {
        BigDecimal percentKept = late
                ? HUNDRED.subtract(BigDecimal.valueOf(assignment.getPenaltyPercent()))
                : HUNDRED;
        return score.multiply(percentKept).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }
}
