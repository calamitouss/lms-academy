package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.Tag;

import java.time.LocalDateTime;
import java.util.List;

/** One course in the list, without its lessons. */
public record CourseSummaryResponse(Long id, String title, CourseLevel level, String instructorName,
                                    List<String> tags, LocalDateTime createdAt) {

    public static CourseSummaryResponse from(Course course) {
        return new CourseSummaryResponse(course.getId(), course.getTitle(), course.getLevel(),
                course.getInstructor().getFullName(),
                course.getTags().stream().map(Tag::getName).sorted().toList(),
                course.getCreatedAt());
    }
}
