package com.route.lms.catalog.dto;

import com.route.lms.course.entity.CourseLevel;

public record CatalogItem(Long id, String title, CourseLevel level, String instructorName, long lessonCount) {
}
