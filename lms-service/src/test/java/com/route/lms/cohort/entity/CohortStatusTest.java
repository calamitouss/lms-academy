package com.route.lms.cohort.entity;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CohortStatusTest {

    @Test
    void onlyThreeManualChangesAreAllowed() {
        List<String> allowed = new ArrayList<>();
        for (CohortStatus from : CohortStatus.values()) {
            for (CohortStatus to : CohortStatus.values()) {
                if (from.canChangeTo(to)) {
                    allowed.add(from + "->" + to);
                }
            }
        }
        assertThat(allowed).containsExactlyInAnyOrder(
                "OPEN->IN_PROGRESS", "OPEN->CANCELLED", "IN_PROGRESS->CANCELLED");
    }
}
