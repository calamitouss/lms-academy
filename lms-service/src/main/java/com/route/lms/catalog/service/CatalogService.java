package com.route.lms.catalog.service;

import com.route.lms.catalog.dto.CatalogCourse;
import com.route.lms.catalog.dto.CatalogItem;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.repository.CourseFilters;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.course.service.CourseCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private static final int MAX_COURSES = 50;

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final CohortRepository cohortRepository;
    private final CourseCacheService courseCache;

    public List<CatalogItem> list() {
        List<Course> courses = courseRepository.findAll(CourseFilters.published(),
                PageRequest.of(0, MAX_COURSES, Sort.by("title"))).getContent();
        if (courses.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> lessons = lessonRepository.countByCourseIds(courses.stream().map(Course::getId).toList())
                .stream().collect(Collectors.toMap(LessonRepository.IdCount::getId, LessonRepository.IdCount::getTotal));
        return courses.stream()
                .map(c -> new CatalogItem(c.getId(), c.getTitle(), c.getLevel(), c.getInstructor().getFullName(),
                        lessons.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    public CatalogCourse details(Long id) {
        CourseDetailsResponse course = courseCache.load(id);
        if (course.status() != CourseStatus.PUBLISHED) {
            throw BusinessException.notFound("Course", id);
        }
        return new CatalogCourse(course.id(), course.title(), course.description(), course.level(),
                course.instructorName(),
                course.prerequisite() == null ? null : course.prerequisite().title(),
                course.lessons().stream()
                        .map(l -> new CatalogCourse.LessonTitle(l.id(), l.title(), l.durationMinutes())).toList(),
                cohortRepository.findByCourseIdOrderByStartDate(id).stream()
                        .filter(c -> c.getStatus() == CohortStatus.OPEN)
                        .map(c -> new CatalogCourse.OpenClass(c.getId(), c.getName(), c.getStartDate(), c.getEndDate(),
                                c.getCapacity())).toList());
    }
}
