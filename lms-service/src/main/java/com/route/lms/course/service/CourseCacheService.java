package com.route.lms.course.service;

import com.route.lms.common.config.CacheConfig;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads course details through the Redis cache.
 * It is a separate class because @Cacheable only works when the method is called from another class.
 */
@Service
@RequiredArgsConstructor
public class CourseCacheService {

    private final CourseRepository courseRepository;

    @Cacheable(cacheNames = CacheConfig.COURSES, key = "#id")
    @Transactional(readOnly = true)
    public CourseDetailsResponse load(Long id) {
        return courseRepository.findWithDetailsById(id)
                .map(CourseDetailsResponse::from)
                .orElseThrow(() -> BusinessException.notFound("Course", id));
    }
}
