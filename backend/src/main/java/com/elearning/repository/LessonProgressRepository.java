package com.elearning.repository;

import com.elearning.model.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    boolean existsByStudentIdAndLessonId(Long studentId, Long lessonId);

    /** Ids of the lessons of one course that a student has completed. */
    @Query("""
            select lp.lesson.id from LessonProgress lp
            where lp.student.id = :studentId and lp.lesson.module.course.id = :courseId
            """)
    Set<Long> findCompletedLessonIds(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
}
