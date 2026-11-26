package com.elearning.repository;

import com.elearning.model.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    @Query("""
            select s from Submission s
            where s.student.id = :studentId and s.assignment.course.id = :courseId
            """)
    List<Submission> findForStudentInCourse(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
}
