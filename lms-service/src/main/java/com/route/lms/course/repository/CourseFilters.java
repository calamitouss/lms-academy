package com.route.lms.course.repository;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class CourseFilters {

    private CourseFilters() {
    }

    public static Specification<Course> published() {
        return (course, query, cb) -> cb.equal(course.get("status"), CourseStatus.PUBLISHED);
    }

    public static Specification<Course> titleContains(String text) {
        // % and _ mean something in LIKE
        String pattern = "%" + text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (course, query, cb) -> cb.like(cb.lower(course.get("title")), pattern, '\\');
    }

    public static Specification<Course> hasLevel(CourseLevel level) {
        return (course, query, cb) -> cb.equal(course.get("level"), level);
    }

    public static Specification<Course> hasTag(String tag) {
        return (course, query, cb) -> cb.equal(course.join("tags").get("name"), tag.trim().toLowerCase(Locale.ROOT));
    }
}
