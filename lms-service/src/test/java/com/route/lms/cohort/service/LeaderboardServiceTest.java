package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.LeaderboardEntry;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.user.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LeaderboardServiceTest {

    @Test
    void sortsByGradeThenNameAndKeepsTen() {
        List<Enrollment> enrollments = new ArrayList<>(List.of(
                student("Omar", "90.00"), student("Ali", "90.00"), student("Mona", "95.50")));
        for (int i = 0; i < 10; i++) {
            enrollments.add(student("Other " + i, "50.00"));
        }

        List<LeaderboardEntry> top = LeaderboardService.rank(enrollments);

        assertThat(top).hasSize(10);
        assertThat(top).extracting(LeaderboardEntry::studentName).startsWith("Mona", "Ali", "Omar", "Other 0");
        assertThat(top).extracting(LeaderboardEntry::rank).startsWith(1, 2, 3).endsWith(10);
    }

    private static Enrollment student(String name, String grade) {
        return Enrollment.builder().student(User.builder().fullName(name).build())
                .finalGrade(new BigDecimal(grade)).build();
    }
}
