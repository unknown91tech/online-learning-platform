package com.elearning.model;

import com.elearning.common.AppTime;
import com.elearning.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Business rules that live in the model classes (no database needed). */
class DomainRulesTest {

    private static final LocalDate START = LocalDate.of(2026, 3, 1);
    private static final LocalDate END = LocalDate.of(2026, 6, 30);

    private Course course;
    private Student student;

    @BeforeEach
    void setUp() {
        Instructor instructor = new Instructor("Laura", "Weber", "laura@test.org", "CS");
        course = new Course("Java", "desc", "Programming", instructor, START, END, 50);
        student = new Student("Mia", "Schneider", "mia@test.org", LocalDate.of(2003, 1, 1));
    }

    private static Instant at(LocalDate day) {
        return day.atTime(23, 59).atZone(AppTime.ZONE).toInstant();
    }

    @Test
    void courseEndBeforeStartIsRejected() {
        Instructor instructor = new Instructor("A", "B", "a@b.org", null);
        assertThrows(ValidationException.class,
                () -> new Course("X", null, "Cat", instructor, END, START, 50));
    }

    @Test
    void assignmentDeadlineMustBeInsideCourse() {
        assertThrows(ValidationException.class,
                () -> course.addAssignment("Too late", null, at(END.plusDays(1)), 10));
        assertThrows(ValidationException.class,
                () -> course.addAssignment("Too early", null, at(START.minusDays(1)), 10));
        Assignment ok = course.addAssignment("Fine", null, at(END), 10);
        assertEquals("Fine", ok.getTitle());
    }

    @Test
    void courseDatesCannotMoveAwayFromExistingDeadlines() {
        course.addAssignment("A1", null, at(LocalDate.of(2026, 6, 15)), 10);
        assertThrows(ValidationException.class,
                () -> course.update("Java", null, "Programming", START, LocalDate.of(2026, 5, 31), 50));
        assertEquals(END, course.getEndDate(), "dates must stay unchanged after a rejected update");
    }

    @Test
    void gradeMustBeBetweenZeroAndMaxPoints() {
        Assignment assignment = course.addAssignment("A1", null, at(LocalDate.of(2026, 4, 1)), 100);
        Submission submission = new Submission(assignment, student, "my answer", at(LocalDate.of(2026, 3, 20)));
        assertThrows(ValidationException.class, () -> submission.grade(101, null));
        assertThrows(ValidationException.class, () -> submission.grade(-1, null));
        submission.grade(100, "perfect");
        assertEquals(100, submission.getGrade());
    }

    @Test
    void submissionAfterDeadlineIsLate() {
        Assignment assignment = course.addAssignment("A1", null, at(LocalDate.of(2026, 4, 1)), 100);
        Submission onTime = new Submission(assignment, student, "x", at(LocalDate.of(2026, 3, 31)));
        Submission late = new Submission(assignment, student, "x", at(LocalDate.of(2026, 4, 2)));
        assertFalse(onTime.isLate());
        assertTrue(late.isLate());
    }

    @Test
    void passMarkIsPercentageOfMaxPointsRoundedUp() {
        Assignment assignment = course.addAssignment("A1", null, at(LocalDate.of(2026, 4, 1)), 75);
        assertEquals(38, assignment.getPassPoints());   // 50% of 75 = 37.5 -> 38
        Submission s = new Submission(assignment, student, "x", at(LocalDate.of(2026, 3, 1)));
        s.grade(37, null);
        assertFalse(s.isPassed());
    }

    @Test
    void gradedSubmissionCannotBeChanged() {
        Assignment assignment = course.addAssignment("A1", null, at(LocalDate.of(2026, 4, 1)), 10);
        Submission s = new Submission(assignment, student, "v1", at(LocalDate.of(2026, 3, 1)));
        s.grade(5, null);
        assertThrows(ValidationException.class, () -> s.resubmit("v2", at(LocalDate.of(2026, 3, 2))));
    }

    @Test
    void lessonsValidateTheirOwnContent() {
        CourseModule module = course.addModule("M1");
        assertThrows(ValidationException.class,
                () -> module.addLesson(new VideoLesson("Video", 5, "ftp://example.org/v.mp4")));
        assertThrows(ValidationException.class,
                () -> module.addLesson(new TextLesson("Text", 5, "too short")));
        Lesson video = module.addLesson(new VideoLesson("Video", 5, "https://example.org/v.mp4"));
        Lesson text = module.addLesson(new TextLesson("Text", 5, "This text is long enough to be a lesson."));
        assertEquals(LessonType.VIDEO, video.getType());
        assertEquals(LessonType.TEXT, text.getType());
        assertEquals(2, text.getOrderIndex());
    }

    @Test
    void invalidEmailIsRejected() {
        assertThrows(ValidationException.class, () -> new Student("A", "B", "anna@@mail", null));
    }

    @Test
    void enrollmentStatusTransitions() {
        Enrollment enrollment = new Enrollment(student, course, Instant.now());
        enrollment.drop();
        assertEquals(EnrollmentStatus.DROPPED, enrollment.getStatus());
        assertThrows(ValidationException.class, () -> enrollment.complete());
        enrollment.reactivate(Instant.now());
        enrollment.complete();
        assertThrows(ValidationException.class, enrollment::drop);
    }

    @Test
    void completionRule() {
        assertTrue(new CompletionStatus(4, 4, 2, 2).isComplete());
        assertFalse(new CompletionStatus(4, 3, 2, 2).isComplete(), "a lesson is missing");
        assertFalse(new CompletionStatus(4, 4, 2, 1).isComplete(), "an assignment is not passed");
        assertFalse(new CompletionStatus(0, 0, 0, 0).isComplete(), "an empty course gives no certificate");
        assertEquals(75, new CompletionStatus(4, 3, 0, 0).lessonPercent());
    }

    @Test
    void certificateCodesAreUniqueAndReadable() {
        String a = Certificate.newCode();
        String b = Certificate.newCode();
        assertTrue(a.matches("CERT-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}"), a);
        assertFalse(a.equals(b));
    }

    @Test
    void archivingAndRestoringACourse() {
        assertFalse(course.isArchived(), "new courses are not archived");
        course.archive();
        assertTrue(course.isArchived());
        assertThrows(ValidationException.class, course::archive, "cannot archive twice");
        course.restore();
        assertFalse(course.isArchived());
        assertThrows(ValidationException.class, course::restore, "cannot restore a course that isn't archived");
    }
}
