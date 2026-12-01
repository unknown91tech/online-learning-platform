package com.elearning.web.dto;

import com.elearning.model.Assignment;
import com.elearning.model.CompletionStatus;
import com.elearning.model.LessonType;
import com.elearning.model.Submission;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * DTOs for courses, modules, lessons, assignments and submissions.
 * Controllers return these instead of JPA entities, which avoids endless JSON loops
 * (course -> module -> course ...) and lazy-loading errors, and hides internal fields.
 */
public final class CourseDtos {

    private CourseDtos() {
    }

    // ----------------------------------------------------------------- requests

    public record CourseRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            @NotBlank @Size(max = 80) String category,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @Min(1) @Max(100) Integer passMarkPercent) {

        public int passMarkOrDefault() {
            return passMarkPercent == null ? 50 : passMarkPercent;
        }
    }

    public record ModuleRequest(@NotBlank @Size(max = 200) String title) {
    }

    /** content = video URL for VIDEO lessons, the lesson text for TEXT lessons. */
    public record LessonRequest(
            @NotNull LessonType type,
            @NotBlank @Size(max = 200) String title,
            @NotNull @Min(1) @Max(600) Integer durationMin,
            @NotBlank String content) {
    }

    public record AssignmentRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            @NotNull Instant deadline,
            @NotNull @Min(1) @Max(1000) Integer maxPoints) {
    }

    public record SubmissionRequest(@NotBlank @Size(max = 20000) String content) {
    }

    public record GradeRequest(@NotNull @Min(0) Integer points, @Size(max = 5000) String feedback) {
    }

    // ----------------------------------------------------------------- responses

    public record LessonDto(long id, LessonType type, String title, int durationMin, int orderIndex,
                            String content, Boolean completed) {
    }

    public record ModuleDto(long id, String title, int orderIndex, List<LessonDto> lessons) {
    }

    public record SubmissionDto(long id, String content, Instant submittedAt, boolean late, Integer grade,
                                String feedback, boolean passed) {

        public static SubmissionDto from(Submission s) {
            return new SubmissionDto(s.getId(), s.getContent(), s.getSubmittedAt(), s.isLate(), s.getGrade(),
                    s.getFeedback(), s.isPassed());
        }
    }

    public record AssignmentDto(long id, String title, String description, Instant deadline, int maxPoints,
                                int passPoints, boolean deadlinePassed, SubmissionDto mySubmission) {

        public static AssignmentDto from(Assignment a, SubmissionDto mySubmission) {
            return new AssignmentDto(a.getId(), a.getTitle(), a.getDescription(), a.getDeadline(),
                    a.getMaxPoints(), a.getPassPoints(), a.isPastDeadline(Instant.now()), mySubmission);
        }
    }

    public record CompletionDto(long totalLessons, long completedLessons, long totalAssignments,
                                long passedAssignments, int lessonPercent, boolean complete) {

        public static CompletionDto from(CompletionStatus s) {
            return new CompletionDto(s.totalLessons(), s.completedLessons(), s.totalAssignments(),
                    s.passedAssignments(), s.lessonPercent(), s.isComplete());
        }
    }

    /**
     * Course page. "viewerAccess" tells the frontend what the current user may see:
     * PUBLIC (outline only), ENROLLED (lesson content + own progress) or OWNER (instructor/admin).
     */
    public record CourseDetailDto(long id, String title, String description, String category,
                                  LocalDate startDate, LocalDate endDate, int passMarkPercent, boolean ended,
                                  boolean archived, long instructorId, String instructorName, long enrollmentCount,
                                  int lessonCount, String viewerAccess, String enrollmentStatus,
                                  List<ModuleDto> modules, List<AssignmentDto> assignments,
                                  CompletionDto progress, String certificateCode) {
    }

    public record CertificateDto(String verificationCode, long courseId, String courseTitle, String studentName,
                                 String instructorName, Instant issuedAt) {
    }

    /** Returned after completing a lesson or grading: the new progress and maybe a fresh certificate. */
    public record ProgressResult(CompletionDto progress, CertificateDto certificate, boolean certificateIssuedNow) {
    }
}
