package com.elearning.query;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Hand-written queries for the instructor area: gradebook and course statistics. */
@Repository
public class InstructorQueries {

    public record GradebookRow(long submissionId, long assignmentId, String assignmentTitle, int maxPoints,
                               Instant deadline, long studentId, String studentName, String studentEmail,
                               String content, Instant submittedAt, boolean late, Integer grade,
                               String feedback) {
    }

    public record CourseStats(long id, String title, String category, LocalDate startDate, LocalDate endDate,
                              boolean archived, long students, long completed, long ungraded,
                              Double averageScorePercent) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public InstructorQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * JOIN QUERY #2 - gradebook: every submission of a course with the assignment and student names
     * (submission -> assignment, submission -> users). Ungraded submissions come first.
     */
    public List<GradebookRow> gradebook(long courseId, boolean ungradedOnly) {
        String sql = """
                SELECT s.id AS submission_id, a.id AS assignment_id, a.title AS assignment_title,
                       a.max_points, a.deadline,
                       u.id AS student_id, u.first_name || ' ' || u.last_name AS student_name, u.email,
                       s.content, s.submitted_at, s.late, s.grade, s.feedback
                FROM submission s
                JOIN assignment a ON a.id = s.assignment_id
                JOIN users u      ON u.id = s.student_id
                WHERE a.course_id = :courseId
                """ + (ungradedOnly ? " AND s.grade IS NULL" : "") + """

                ORDER BY (s.grade IS NULL) DESC, a.deadline, s.submitted_at
                LIMIT 1000
                """;
        return jdbc.query(sql, new MapSqlParameterSource("courseId", courseId), (rs, i) -> new GradebookRow(
                rs.getLong("submission_id"), rs.getLong("assignment_id"), rs.getString("assignment_title"),
                rs.getInt("max_points"), SqlRows.instant(rs, "deadline"),
                rs.getLong("student_id"), rs.getString("student_name"), rs.getString("email"),
                rs.getString("content"), SqlRows.instant(rs, "submitted_at"), rs.getBoolean("late"),
                SqlRows.nullableInt(rs, "grade"), rs.getString("feedback")));
    }

    /** JOIN QUERY #4 - per-course statistics for the instructor dashboard. */
    public List<CourseStats> courseStats(long instructorId) {
        String sql = """
                SELECT c.id, c.title, c.category, c.start_date, c.end_date, c.archived,
                       (SELECT COUNT(*) FROM enrollment e
                         WHERE e.course_id = c.id AND e.status <> 'DROPPED') AS students,
                       (SELECT COUNT(*) FROM enrollment e
                         WHERE e.course_id = c.id AND e.status = 'COMPLETED') AS completed,
                       (SELECT COUNT(*) FROM submission s
                          JOIN assignment a ON a.id = s.assignment_id
                         WHERE a.course_id = c.id AND s.grade IS NULL) AS ungraded,
                       (SELECT ROUND(AVG(s.grade * 100.0 / a.max_points), 1) FROM submission s
                          JOIN assignment a ON a.id = s.assignment_id
                         WHERE a.course_id = c.id AND s.grade IS NOT NULL) AS avg_score
                FROM course c
                WHERE c.instructor_id = :instructorId
                ORDER BY c.start_date DESC, c.id DESC
                """;
        return jdbc.query(sql, Map.of("instructorId", instructorId), (rs, i) -> new CourseStats(
                rs.getLong("id"), rs.getString("title"), rs.getString("category"),
                SqlRows.date(rs, "start_date"), SqlRows.date(rs, "end_date"), rs.getBoolean("archived"),
                rs.getLong("students"), rs.getLong("completed"), rs.getLong("ungraded"),
                SqlRows.nullableDouble(rs, "avg_score")));
    }
}
