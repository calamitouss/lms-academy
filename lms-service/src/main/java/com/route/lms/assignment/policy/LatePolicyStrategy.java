package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Strategy: one class per late policy
public interface LatePolicyStrategy {

    boolean acceptAndCheckLate(Assignment assignment, LocalDateTime submittedAt);

    BigDecimal finalScore(Assignment assignment, BigDecimal score, boolean late);
}
