package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class LatePolicyTest {

    private static final LocalDateTime DUE = LocalDateTime.of(2027, 3, 1, 23, 59);

    private final LatePolicyFactory factory = new LatePolicyFactory(new RejectLatePolicy(), new FixedPenaltyPolicy());
    private final Assignment assignment = Assignment.builder().dueAt(DUE).maxScore(100).penaltyPercent(10).build();

    @Test
    void rejectLate_acceptsUntilTheDeadlineAndRefusesAfterIt() {
        LatePolicyStrategy policy = factory.forPolicy(LatePolicy.REJECT_LATE);

        assertThat(policy.acceptAndCheckLate(assignment, DUE)).isFalse();
        BusinessException ex = catchThrowableOfType(BusinessException.class,
                () -> policy.acceptAndCheckLate(assignment, DUE.plusSeconds(1)));
        assertThat(ex.getCode()).isEqualTo(ErrorCode.DEADLINE_PASSED);
    }

    @Test
    void fixedPenalty_acceptsLateWorkAndReducesTheScore() {
        LatePolicyStrategy policy = factory.forPolicy(LatePolicy.FIXED_PENALTY);

        assertThat(policy.acceptAndCheckLate(assignment, DUE)).isFalse();
        assertThat(policy.acceptAndCheckLate(assignment, DUE.plusSeconds(1))).isTrue();
        assertThat(policy.finalScore(assignment, new BigDecimal("80"), false)).isEqualTo("80.00");
        assertThat(policy.finalScore(assignment, new BigDecimal("80"), true)).isEqualTo("72.00");
        assertThat(policy.finalScore(assignment, new BigDecimal("77.55"), true)).isEqualTo("69.80"); // 69.795
    }
}
