package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Component
@Qualifier("REJECT_LATE")
public class RejectLatePolicy implements LatePolicyStrategy {

    @Override
    public boolean acceptAndCheckLate(Assignment assignment, LocalDateTime submittedAt) {
        if (submittedAt.isAfter(assignment.getDueAt())) {
            throw new BusinessException(ErrorCode.DEADLINE_PASSED, "The deadline of this assignment has passed");
        }
        return false;
    }

    @Override
    public BigDecimal finalScore(Assignment assignment, BigDecimal score, boolean late) {
        return score.setScale(2, RoundingMode.HALF_UP);
    }
}
