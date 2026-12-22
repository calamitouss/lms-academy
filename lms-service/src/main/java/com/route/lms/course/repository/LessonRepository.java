package com.route.lms.course.repository;

import com.route.lms.course.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    long countByCourseId(Long courseId);

    Optional<Lesson> findByIdAndCourseId(Long id, Long courseId);

    @Query("select l.course.id as id, count(l) as total from Lesson l where l.course.id in :courseIds group by l.course.id")
    List<IdCount> countByCourseIds(Collection<Long> courseIds);

    /** One row of a "count per id" query. */
    interface IdCount {
        Long getId();

        Long getTotal();
    }
}
