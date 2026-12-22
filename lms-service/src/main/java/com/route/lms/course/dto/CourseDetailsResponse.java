package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.entity.Tag;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** The full course. This is also what is stored in Redis. */
public record CourseDetailsResponse(
        Long id, String title, String description, CourseLevel level, CourseStatus status,
        Long instructorId, String instructorName, Prerequisite prerequisite,
        List<String> tags, List<LessonResponse> lessons,
        LocalDateTime createdAt, LocalDateTime updatedAt) {

    public record Prerequisite(Long id, String title) {
    }

    public static CourseDetailsResponse from(Course course) {
        Course required = course.getPrerequisite();
        return new CourseDetailsResponse(
                course.getId(), course.getTitle(), course.getDescription(), course.getLevel(), course.getStatus(),
                course.getInstructor().getId(), course.getInstructor().getFullName(),
                required == null ? null : new Prerequisite(required.getId(), required.getTitle()),
                course.getTags().stream().map(Tag::getName).sorted().toList(),
                course.getLessons().stream()
                        .sorted(Comparator.comparing(Lesson::getOrderIndex))
                        .map(LessonResponse::from).toList(),
                course.getCreatedAt(), course.getUpdatedAt());
    }
}
