package com.elearning.web;

import com.elearning.query.InstructorQueries.CourseStats;
import com.elearning.query.InstructorQueries.GradebookRow;
import com.elearning.query.ProgressQueries.StudentInCourse;
import com.elearning.service.InstructorService;
import com.elearning.web.dto.CourseDtos.AssignmentRequest;
import com.elearning.web.dto.CourseDtos.CourseRequest;
import com.elearning.web.dto.CourseDtos.GradeRequest;
import com.elearning.web.dto.CourseDtos.LessonRequest;
import com.elearning.web.dto.CourseDtos.ModuleRequest;
import com.elearning.web.dto.CourseDtos.SubmissionDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Instructor endpoints (role INSTRUCTOR required): CRUD for course content and grading. */
@RestController
@RequestMapping("/api/instructor")
public class InstructorController {

    private final InstructorService service;

    public InstructorController(InstructorService service) {
        this.service = service;
    }

    @GetMapping("/courses")
    public List<CourseStats> myCourses() {
        return service.myCourses();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> createCourse(@Valid @RequestBody CourseRequest request) {
        return Map.of("id", service.createCourse(request));
    }

    @PutMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateCourse(@PathVariable long id, @Valid @RequestBody CourseRequest request) {
        service.updateCourse(id, request);
    }

    /** Deletes the course, or archives it if students are enrolled: { "outcome": "DELETED" | "ARCHIVED" }. */
    @DeleteMapping("/courses/{id}")
    public Map<String, String> deleteCourse(@PathVariable long id) {
        return Map.of("outcome", service.deleteCourse(id).name());
    }

    @PutMapping("/courses/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restoreCourse(@PathVariable long id) {
        service.restoreCourse(id);
    }

    @PostMapping("/courses/{id}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> addModule(@PathVariable long id, @Valid @RequestBody ModuleRequest request) {
        return Map.of("id", service.addModule(id, request.title()));
    }

    @PutMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameModule(@PathVariable long id, @Valid @RequestBody ModuleRequest request) {
        service.renameModule(id, request.title());
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable long id) {
        service.deleteModule(id);
    }

    @PostMapping("/modules/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> addLesson(@PathVariable long id, @Valid @RequestBody LessonRequest request) {
        return Map.of("id", service.addLesson(id, request));
    }

    @PutMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateLesson(@PathVariable long id, @Valid @RequestBody LessonRequest request) {
        service.updateLesson(id, request);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable long id) {
        service.deleteLesson(id);
    }

    @PostMapping("/courses/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> addAssignment(@PathVariable long id, @Valid @RequestBody AssignmentRequest request) {
        return Map.of("id", service.addAssignment(id, request));
    }

    @PutMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateAssignment(@PathVariable long id, @Valid @RequestBody AssignmentRequest request) {
        service.updateAssignment(id, request);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAssignment(@PathVariable long id) {
        service.deleteAssignment(id);
    }

    @GetMapping("/courses/{id}/gradebook")
    public List<GradebookRow> gradebook(@PathVariable long id,
                                        @RequestParam(defaultValue = "false") boolean ungradedOnly) {
        return service.gradebook(id, ungradedOnly);
    }

    @GetMapping("/courses/{id}/students")
    public List<StudentInCourse> students(@PathVariable long id) {
        return service.students(id);
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionDto grade(@PathVariable long id, @Valid @RequestBody GradeRequest request) {
        return service.grade(id, request);
    }
}
