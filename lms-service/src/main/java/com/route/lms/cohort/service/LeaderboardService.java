package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.LeaderboardEntry;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private static final int TOP = 10;

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;

    /** Empty until the cohort is closed, because there are no final grades before that. */
    @Transactional(readOnly = true)
    public List<LeaderboardEntry> top(Long cohortId, AuthUser user) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> BusinessException.notFound("Cohort", cohortId));
        boolean allowed = user.isAdmin() || cohort.getCourse().isTaughtBy(user.id())
                || enrollmentRepository.existsByStudentIdAndCohortIdAndStatusNot(
                        user.id(), cohortId, EnrollmentStatus.WITHDRAWN);
        if (!allowed) {
            throw BusinessException.forbidden("You are not part of this cohort");
        }
        return rank(enrollmentRepository.findByCohortIdAndStatusNotAndFinalGradeNotNull(
                cohortId, EnrollmentStatus.WITHDRAWN));
    }

    /** Best grade first. Students with the same grade are ordered by name. */
    static List<LeaderboardEntry> rank(List<Enrollment> enrollments) {
        List<Enrollment> best = enrollments.stream()
                .sorted(Comparator.comparing(Enrollment::getFinalGrade).reversed()
                        .thenComparing(e -> e.getStudent().getFullName()))
                .limit(TOP)
                .toList();
        return IntStream.range(0, best.size())
                .mapToObj(i -> new LeaderboardEntry(i + 1, best.get(i).getStudent().getId(),
                        best.get(i).getStudent().getFullName(), best.get(i).getFinalGrade()))
                .toList();
    }
}
