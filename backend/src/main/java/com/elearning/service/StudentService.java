package com.elearning.service;

import com.elearning.exception.ConflictException;
import com.elearning.exception.ForbiddenException;
import com.elearning.exception.NotFoundException;
import com.elearning.exception.ValidationException;
import com.elearning.model.Assignment;
import com.elearning.model.Course;
import com.elearning.model.Enrollment;
import com.elearning.model.EnrollmentStatus;
import com.elearning.model.Lesson;
import com.elearning.model.LessonProgress;
import com.elearning.model.Student;
import com.elearning.model.Submission;
import com.elearning.query.ProgressQueries;
import com.elearning.query.ProgressQueries.CourseProgress;
import com.elearning.repository.AssignmentRepository;
import com.elearning.repository.CourseRepository;
import com.elearning.repository.EnrollmentRepository;
import com.elearning.repository.LessonProgressRepository;
import com.elearning.repository.LessonRepository;
import com.elearning.repository.StudentRepository;
import com.elearning.repository.SubmissionRepository;
import com.elearning.security.CurrentUser;
import com.elearning.web.dto.CourseDtos.CertificateDto;
import com.elearning.web.dto.CourseDtos.ProgressResult;
import com.elearning.web.dto.CourseDtos.SubmissionDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Everything a student does: enroll, complete lessons, submit assignments, see progress. */
@Service
public class StudentService {

    private final CurrentUser currentUser;
    private final StudentRepository students;
    private final CourseRepository courses;
    private final LessonRepository lessons;
    private final AssignmentRepository assignments;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository progress;
    private final SubmissionRepository submissions;
    private final ProgressQueries progressQueries;
    private final CertificateService certificateService;

    public StudentService(CurrentUser currentUser, StudentRepository students, CourseRepository courses,
                          LessonRepository lessons, AssignmentRepository assignments,
                          EnrollmentRepository enrollments, LessonProgressRepository progress,
                          SubmissionRepository submissions, ProgressQueries progressQueries,
                          CertificateService certificateService) {
        this.currentUser = currentUser;
        this.students = students;
        this.courses = courses;
        this.lessons = lessons;
        this.assignments = assignments;
        this.enrollments = enrollments;
        this.progress = progress;
        this.submissions = submissions;
        this.progressQueries = progressQueries;
        this.certificateService = certificateService;
    }

    /** Rules: course exists, is not archived, has not ended, and the student is not already enrolled. */
    @Transactional
    public void enroll(long courseId) {
        Student student = me();
        Course course = courses.findById(courseId).orElseThrow(() -> new NotFoundException("Course", courseId));
        if (course.isArchived()) {
            throw new ValidationException("This course is no longer offered - enrollment is closed");
        }
        if (course.hasEnded()) {
            throw new ValidationException("This course ended on " + course.getEndDate() + " - enrollment is closed");
        }
        Instant now = Instant.now();
        enrollments.findByStudentIdAndCourseId(student.getId(), courseId).ifPresentOrElse(
                existing -> {
                    if (existing.getStatus() != EnrollmentStatus.DROPPED) {
                        throw new ConflictException("You are already enrolled in this course");
                    }
                    existing.reactivate(now);
                },
                () -> enrollments.save(new Enrollment(student, course, now)));
    }

    @Transactional
    public void drop(long courseId) {
        Enrollment enrollment = enrollments.findByStudentIdAndCourseId(currentUser.id(), courseId)
                .orElseThrow(() -> new NotFoundException("Enrollment for course", courseId));
        enrollment.drop();
    }

    @Transactional(readOnly = true)
    public List<CourseProgress> myCourses() {
        return progressQueries.coursesOfStudent(currentUser.id());
    }

    /** Marks a lesson as done (idempotent) and checks whether the course is now complete. */
    @Transactional
    public ProgressResult completeLesson(long lessonId) {
        Student student = me();
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson", lessonId));
        long courseId = lesson.getModule().getCourse().getId();
        requireEnrolled(student.getId(), courseId);

        if (!progress.existsByStudentIdAndLessonId(student.getId(), lessonId)) {
            // flush so the hand-written certificate query below already sees the new row
            progress.saveAndFlush(new LessonProgress(student, lesson, Instant.now()));
        }
        return certificateService.checkAndIssue(student.getId(), courseId);
    }

    /** Submits (or updates, while ungraded) an answer. Submissions after the deadline are flagged as late. */
    @Transactional
    public SubmissionDto submit(long assignmentId, String content) {
        Student student = me();
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException("Assignment", assignmentId));
        requireEnrolled(student.getId(), assignment.getCourse().getId());

        Instant now = Instant.now();
        Submission submission = submissions.findByAssignmentIdAndStudentId(assignmentId, student.getId())
                .map(existing -> {
                    existing.resubmit(content, now);
                    return existing;
                })
                .orElseGet(() -> submissions.save(new Submission(assignment, student, content, now)));
        return SubmissionDto.from(submission);
    }

    @Transactional(readOnly = true)
    public List<CertificateDto> myCertificates() {
        return certificateService.forStudent(currentUser.id());
    }

    /** Package-private so the quiz service uses exactly the same access rule. */
    void requireEnrolled(long studentId, long courseId) {
        Enrollment enrollment = enrollments.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new ForbiddenException("Enroll in the course first"));
        if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw new ForbiddenException("You dropped this course. Enroll again to continue.");
        }
    }

    private Student me() {
        long id = currentUser.id();
        return students.findById(id).orElseThrow(() -> new ForbiddenException("Only students can do this"));
    }
}
