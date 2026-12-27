package com.route.lms.catalog.dto;

import com.route.lms.course.entity.CourseLevel;

import java.time.LocalDate;
import java.util.List;

public record CatalogCourse(Long id, String title, String description, CourseLevel level, String instructorName,
                            String prerequisiteTitle, List<LessonTitle> lessons, List<OpenClass> openClasses) {

    public record LessonTitle(Long id, String title, Integer durationMinutes) {
    }

    public record OpenClass(Long id, String name, LocalDate startDate, LocalDate endDate, Integer capacity) {
    }
}
