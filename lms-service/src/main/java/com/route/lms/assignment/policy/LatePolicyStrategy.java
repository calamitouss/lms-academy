package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Strategy pattern: one class per late policy. A new policy means a new class, not a new "if". */
public interface LatePolicyStrategy {

    /** Called when a student submits. Returns true if the submission is late, or refuses it. */
    boolean acceptAndCheckLate(Assignment assignment, LocalDateTime submittedAt);

    /** Called when the instructor grades. Returns the score after any penalty. */
    BigDecimal finalScore(Assignment assignment, BigDecimal score, boolean late);
}
