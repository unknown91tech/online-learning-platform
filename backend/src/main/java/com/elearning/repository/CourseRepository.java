package com.elearning.repository;

import com.elearning.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @Query("select distinct c.category from Course c where c.archived = false order by c.category")
    List<String> findAllCategories();
}
