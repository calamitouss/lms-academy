package com.route.lms.progress.repository;

import com.route.lms.course.repository.LessonRepository.IdCount;
import com.route.lms.progress.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    Optional<LessonProgress> findByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);

    long countByEnrollmentId(Long enrollmentId);

    @Query("""
            select p.enrollment.id as id, count(p) as total from LessonProgress p
            where p.enrollment.student.id = :studentId group by p.enrollment.id""")
    List<IdCount> countByStudentId(Long studentId);
}
