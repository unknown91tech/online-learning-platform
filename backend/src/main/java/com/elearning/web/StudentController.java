package com.elearning.web;

import com.elearning.query.ProgressQueries.CourseProgress;
import com.elearning.service.QuizService;
import com.elearning.service.StudentService;
import com.elearning.web.dto.CourseDtos.CertificateDto;
import com.elearning.web.dto.CourseDtos.ProgressResult;
import com.elearning.web.dto.CourseDtos.SubmissionDto;
import com.elearning.web.dto.CourseDtos.SubmissionRequest;
import com.elearning.web.dto.QuizDtos.QuizDto;
import com.elearning.web.dto.QuizDtos.QuizResultDto;
import com.elearning.web.dto.QuizDtos.QuizSubmission;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Student endpoints (role STUDENT required, see SecurityConfig). */
@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentService studentService;
    private final QuizService quizService;

    public StudentController(StudentService studentService, QuizService quizService) {
        this.studentService = studentService;
        this.quizService = quizService;
    }

    @PostMapping("/courses/{courseId}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enroll(@PathVariable long courseId) {
        studentService.enroll(courseId);
    }

    @DeleteMapping("/courses/{courseId}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void drop(@PathVariable long courseId) {
        studentService.drop(courseId);
    }

    @GetMapping("/courses")
    public List<CourseProgress> myCourses() {
        return studentService.myCourses();
    }

    @PostMapping("/lessons/{lessonId}/complete")
    public ProgressResult completeLesson(@PathVariable long lessonId) {
        return studentService.completeLesson(lessonId);
    }

    @PostMapping("/assignments/{assignmentId}/submission")
    public SubmissionDto submit(@PathVariable long assignmentId, @Valid @RequestBody SubmissionRequest request) {
        return studentService.submit(assignmentId, request.content());
    }

    @GetMapping("/certificates")
    public List<CertificateDto> certificates() {
        return studentService.myCertificates();
    }

    /** AI practice quiz for a lesson: 5 questions, the answers stay on the server until submit. */
    @PostMapping("/lessons/{lessonId}/quiz")
    public QuizDto generateQuiz(@PathVariable long lessonId, HttpSession session) {
        return quizService.generate(lessonId, session);
    }

    @PostMapping("/quizzes/{quizId}/submit")
    public QuizResultDto submitQuiz(@PathVariable String quizId, @Valid @RequestBody QuizSubmission request,
                                   HttpSession session) {
        return quizService.submit(quizId, request.answers(), session);
    }
}
