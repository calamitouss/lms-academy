package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.LatePolicy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Factory pattern: gives the right strategy for a policy, so the services need no if/switch. */
@Component
public class LatePolicyFactory {

    private final Map<LatePolicy, LatePolicyStrategy> strategies;

    public LatePolicyFactory(@Qualifier("REJECT_LATE") LatePolicyStrategy rejectLate,
                             @Qualifier("FIXED_PENALTY") LatePolicyStrategy fixedPenalty) {
        this.strategies = Map.of(
                LatePolicy.REJECT_LATE, rejectLate,
                LatePolicy.FIXED_PENALTY, fixedPenalty);
    }

    public LatePolicyStrategy forPolicy(LatePolicy policy) {
        return strategies.get(policy);
    }
}
