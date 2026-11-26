package com.elearning.importer;

import com.elearning.model.LessonType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Plain data read from the Excel sheets, already validated. "ref" is the id used inside the Excel
 * file to link rows (e.g. a course row points to an instructor ref); the database assigns real ids.
 */
public final class ImportRows {

    private ImportRows() {
    }

    public record StudentRow(String ref, String firstName, String lastName, String email, LocalDate dateOfBirth) {
    }

    public record InstructorRow(String ref, String firstName, String lastName, String email, String department) {
    }

    public record CourseRow(String ref, String title, String description, String category, String instructorRef,
                            LocalDate startDate, LocalDate endDate) {
    }

    public record ModuleRow(String ref, String courseRef, String title, int orderIndex) {
    }

    public record LessonRow(String ref, String moduleRef, String title, LessonType type, String videoUrl,
                            String content, int durationMin, int orderIndex) {
    }

    public record AssignmentRow(String ref, String courseRef, String title, String description, Instant deadline,
                                int maxPoints) {
    }

    public record EnrollmentRow(String studentRef, String courseRef, Instant enrolledAt) {
    }

    /** One rejected row and the reason, shown to the admin after the import. */
    public record RowError(String sheet, int row, String message) {
    }

    /** Everything that passed validation, plus the list of rejected rows. */
    public static final class ImportPlan {
        public final List<StudentRow> students = new ArrayList<>();
        public final List<InstructorRow> instructors = new ArrayList<>();
        public final List<CourseRow> courses = new ArrayList<>();
        public final List<ModuleRow> modules = new ArrayList<>();
        public final List<LessonRow> lessons = new ArrayList<>();
        public final List<AssignmentRow> assignments = new ArrayList<>();
        public final List<EnrollmentRow> enrollments = new ArrayList<>();
        public final List<RowError> errors = new ArrayList<>();
        public int rowsRead;
    }
}
