package com.elearning.service;

import com.elearning.exception.ForbiddenException;
import com.elearning.exception.NotFoundException;
import com.elearning.exception.ValidationException;
import com.elearning.model.Assignment;
import com.elearning.model.Course;
import com.elearning.model.CourseModule;
import com.elearning.model.Instructor;
import com.elearning.model.Lesson;
import com.elearning.model.Submission;
import com.elearning.model.TextLesson;
import com.elearning.model.VideoLesson;
import com.elearning.query.CatalogQueries;
import com.elearning.query.InstructorQueries;
import com.elearning.query.InstructorQueries.CourseStats;
import com.elearning.query.InstructorQueries.GradebookRow;
import com.elearning.query.ProgressQueries;
import com.elearning.query.ProgressQueries.StudentInCourse;
import com.elearning.repository.AssignmentRepository;
import com.elearning.repository.CourseModuleRepository;
import com.elearning.repository.CourseRepository;
import com.elearning.repository.InstructorRepository;
import com.elearning.repository.LessonRepository;
import com.elearning.repository.SubmissionRepository;
import com.elearning.security.CurrentUser;
import com.elearning.web.dto.CourseDtos.AssignmentRequest;
import com.elearning.web.dto.CourseDtos.CourseRequest;
import com.elearning.web.dto.CourseDtos.GradeRequest;
import com.elearning.web.dto.CourseDtos.LessonRequest;
import com.elearning.web.dto.CourseDtos.SubmissionDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Instructor actions: CRUD for courses, modules, lessons and assignments, plus grading.
 * Every method checks ownership: an instructor can only change their own courses.
 * (Admins never get here: SecurityConfig allows /api/instructor/** for the INSTRUCTOR role only.)
 */
@Service
public class InstructorService {

    private final CurrentUser currentUser;
    private final InstructorRepository instructors;
    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final InstructorQueries instructorQueries;
    private final ProgressQueries progressQueries;
    private final CatalogQueries catalogQueries;
    private final CertificateService certificateService;

    public InstructorService(CurrentUser currentUser, InstructorRepository instructors, CourseRepository courses,
                             CourseModuleRepository modules, LessonRepository lessons,
                             AssignmentRepository assignments, SubmissionRepository submissions,
                             InstructorQueries instructorQueries, ProgressQueries progressQueries,
                             CatalogQueries catalogQueries, CertificateService certificateService) {
        this.currentUser = currentUser;
        this.instructors = instructors;
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.assignments = assignments;
        this.submissions = submissions;
        this.instructorQueries = instructorQueries;
        this.progressQueries = progressQueries;
        this.catalogQueries = catalogQueries;
        this.certificateService = certificateService;
    }

    // ------------------------------------------------------------------ courses

    @Transactional(readOnly = true)
    public List<CourseStats> myCourses() {
        return instructorQueries.courseStats(currentUser.id());
    }

    @Transactional
    public long createCourse(CourseRequest r) {
        long id = currentUser.id();
        Instructor instructor = instructors.findById(id)
                .orElseThrow(() -> new ForbiddenException("Only instructors can create courses"));
        Course course = new Course(r.title(), r.description(), r.category(), instructor,
                r.startDate(), r.endDate(), r.passMarkOrDefault());
        return courses.save(course).getId();
    }

    @Transactional
    public void updateCourse(long courseId, CourseRequest r) {
        Course course = ownCourse(courseId);
        course.update(r.title(), r.description(), r.category(), r.startDate(), r.endDate(), r.passMarkOrDefault());
    }

    public enum DeleteOutcome { DELETED, ARCHIVED }

    /**
     * "Delete course". Without students the course is really deleted (modules, lessons and assignments go
     * with it). With enrolled students it is archived instead: deleting would wipe their progress, grades and
     * certificates, so the course only leaves the catalog and stops taking new students.
     */
    @Transactional
    public DeleteOutcome deleteCourse(long courseId) {
        Course course = ownCourse(courseId);
        if (catalogQueries.countActiveEnrollments(courseId) > 0) {
            if (!course.isArchived()) {
                course.archive();
            }
            return DeleteOutcome.ARCHIVED;
        }
        courses.delete(course);
        return DeleteOutcome.DELETED;
    }

    /** Puts an archived course back into the catalog. */
    @Transactional
    public void restoreCourse(long courseId) {
        ownCourse(courseId).restore();
    }

    // ------------------------------------------------------------------ modules

    @Transactional
    public long addModule(long courseId, String title) {
        Course course = ownCourse(courseId);
        CourseModule module = course.addModule(title);
        return modules.save(module).getId();
    }

    @Transactional
    public void renameModule(long moduleId, String title) {
        ownModule(moduleId).rename(title);
    }

    @Transactional
    public void deleteModule(long moduleId) {
        CourseModule module = ownModule(moduleId);
        module.getCourse().removeModule(module);
    }

    // ------------------------------------------------------------------ lessons

    @Transactional
    public long addLesson(long moduleId, LessonRequest r) {
        CourseModule module = ownModule(moduleId);
        Lesson lesson = module.addLesson(createLesson(r));
        return lessons.save(lesson).getId();
    }

    /** Factory: the request's type decides which Lesson subclass is created. */
    private static Lesson createLesson(LessonRequest r) {
        return switch (r.type()) {
            case VIDEO -> new VideoLesson(r.title(), r.durationMin(), r.content());
            case TEXT -> new TextLesson(r.title(), r.durationMin(), r.content());
        };
    }

    @Transactional
    public void updateLesson(long lessonId, LessonRequest r) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson", lessonId));
        requireOwner(lesson.getModule().getCourse());
        if (lesson.getType() != r.type()) {
            throw new ValidationException("The lesson type cannot be changed. Delete it and create a new lesson.");
        }
        lesson.updateBasics(r.title(), r.durationMin());
        lesson.changeContent(r.content());   // polymorphic: URL check for video, length check for text
    }

    @Transactional
    public void deleteLesson(long lessonId) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> new NotFoundException("Lesson", lessonId));
        requireOwner(lesson.getModule().getCourse());
        lesson.getModule().removeLesson(lesson);
    }

    // ------------------------------------------------------------------ assignments

    @Transactional
    public long addAssignment(long courseId, AssignmentRequest r) {
        Course course = ownCourse(courseId);
        Assignment assignment = course.addAssignment(r.title(), r.description(), r.deadline(), r.maxPoints());
        return assignments.save(assignment).getId();
    }

    @Transactional
    public void updateAssignment(long assignmentId, AssignmentRequest r) {
        Assignment assignment = ownAssignment(assignmentId);
        assignment.update(r.title(), r.description(), r.deadline(), r.maxPoints());
    }

    @Transactional
    public void deleteAssignment(long assignmentId) {
        Assignment assignment = ownAssignment(assignmentId);
        assignment.getCourse().removeAssignment(assignment);
    }

    // ------------------------------------------------------------------ grading

    @Transactional(readOnly = true)
    public List<GradebookRow> gradebook(long courseId, boolean ungradedOnly) {
        ownCourse(courseId);
        return instructorQueries.gradebook(courseId, ungradedOnly);
    }

    @Transactional(readOnly = true)
    public List<StudentInCourse> students(long courseId) {
        ownCourse(courseId);
        return progressQueries.studentsOfCourse(courseId);
    }

    /** Grades a submission (0..maxPoints, enforced by Submission) and re-checks the certificate rule. */
    @Transactional
    public SubmissionDto grade(long submissionId, GradeRequest r) {
        Submission submission = submissions.findById(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission", submissionId));
        Course course = submission.getAssignment().getCourse();
        requireOwner(course);
        submission.grade(r.points(), r.feedback());
        submissions.flush();
        certificateService.checkAndIssue(submission.getStudent().getId(), course.getId());
        return SubmissionDto.from(submission);
    }

    // ------------------------------------------------------------------ ownership helpers

    private Course ownCourse(long courseId) {
        Course course = courses.findById(courseId).orElseThrow(() -> new NotFoundException("Course", courseId));
        requireOwner(course);
        return course;
    }

    private CourseModule ownModule(long moduleId) {
        CourseModule module = modules.findById(moduleId)
                .orElseThrow(() -> new NotFoundException("Module", moduleId));
        requireOwner(module.getCourse());
        return module;
    }

    private Assignment ownAssignment(long assignmentId) {
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException("Assignment", assignmentId));
        requireOwner(assignment.getCourse());
        return assignment;
    }

    private void requireOwner(Course course) {
        if (!course.isTaughtBy(currentUser.id())) {
            throw new ForbiddenException("You can only change your own courses");
        }
    }
}
