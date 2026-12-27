package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CohortService {

    private final CohortRepository cohortRepository;
    private final CourseRepository courseRepository;
    private final Clock clock;

    @Transactional
    public CohortResponse open(CohortRequest request) {
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> BusinessException.notFound("Course", request.courseId()));
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.COURSE_NOT_PUBLISHED, "The course must be PUBLISHED first");
        }
        if (!request.endDate().isAfter(LocalDate.now(clock))) {
            throw BusinessException.invalidField("endDate", "must be in the future");
        }
        return CohortResponse.from(cohortRepository.save(Cohort.builder()
                .course(course)
                .name(request.name())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .capacity(request.capacity())
                .status(CohortStatus.OPEN)
                .build()));
    }

    @Transactional
    public CohortResponse changeStatus(Long id, CohortStatus target) {
        Cohort cohort = cohortRepository.findWithCourseById(id)
                .orElseThrow(() -> BusinessException.notFound("Cohort", id));
        if (!cohort.getStatus().canChangeTo(target)) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "A cohort cannot change from " + cohort.getStatus() + " to " + target);
        }
        cohort.setStatus(target);
        return CohortResponse.from(cohort);
    }

    @Transactional(readOnly = true)
    public List<CohortResponse> listAll() {
        return cohortRepository.findAllByOrderByStartDateDesc().stream().map(CohortResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CohortResponse> listByCourse(Long courseId) {
        return cohortRepository.findByCourseIdOrderByStartDate(courseId).stream().map(CohortResponse::from).toList();
    }
}
