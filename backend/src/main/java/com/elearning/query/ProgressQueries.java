package com.elearning.query;

import com.elearning.model.CompletionStatus;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Hand-written join queries about student progress. */
@Repository
public class ProgressQueries {

    public record CourseProgress(long courseId, String title, String category, LocalDate endDate,
                                 boolean archived, String instructorName, String status, Instant enrolledAt,
                                 long totalLessons, long completedLessons, String certificateCode) {

        public int percent() {
            return totalLessons == 0 ? 0 : (int) Math.round(completedLessons * 100.0 / totalLessons);
        }
    }

    public record StudentInCourse(long studentId, String name, String email, String status, Instant enrolledAt,
                                  long completedLessons, long submissions) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public ProgressQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * JOIN QUERY #1 - "My courses": every course a student is enrolled in, with how many lessons
     * exist and how many the student completed (enrollment -> course -> module -> lesson -> progress).
     */
    public List<CourseProgress> coursesOfStudent(long studentId) {
        String sql = """
                SELECT c.id AS course_id, c.title, c.category, c.end_date, c.archived,
                       u.first_name || ' ' || u.last_name AS instructor_name,
                       e.status, e.enrolled_at,
                       COUNT(DISTINCT l.id)         AS total_lessons,
                       COUNT(DISTINCT lp.lesson_id) AS completed_lessons,
                       cert.verification_code
                FROM enrollment e
                JOIN course c          ON c.id = e.course_id
                JOIN users u           ON u.id = c.instructor_id
                LEFT JOIN module m     ON m.course_id = c.id
                LEFT JOIN lesson l     ON l.module_id = m.id
                LEFT JOIN lesson_progress lp
                       ON lp.lesson_id = l.id AND lp.student_id = e.student_id
                LEFT JOIN certificate cert ON cert.enrollment_id = e.id
                WHERE e.student_id = :studentId
                  AND e.status <> 'DROPPED'
                GROUP BY c.id, c.title, c.category, c.end_date, c.archived, u.first_name, u.last_name,
                         e.status, e.enrolled_at, cert.verification_code
                ORDER BY e.enrolled_at DESC
                """;
        return jdbc.query(sql, Map.of("studentId", studentId), (rs, i) -> new CourseProgress(
                rs.getLong("course_id"), rs.getString("title"), rs.getString("category"),
                SqlRows.date(rs, "end_date"), rs.getBoolean("archived"), rs.getString("instructor_name"),
                rs.getString("status"),
                SqlRows.instant(rs, "enrolled_at"), rs.getLong("total_lessons"), rs.getLong("completed_lessons"),
                rs.getString("verification_code")));
    }

    /**
     * JOIN QUERY #3 - certificate eligibility: counts lessons, completed lessons, assignments and
     * passed assignments (grade >= pass mark % of max points) for one student in one course.
     */
    public CompletionStatus completionStatus(long studentId, long courseId) {
        String sql = """
                SELECT
                  (SELECT COUNT(*)
                     FROM lesson l
                     JOIN module m ON m.id = l.module_id
                    WHERE m.course_id = :courseId) AS total_lessons,
                  (SELECT COUNT(*)
                     FROM lesson_progress lp
                     JOIN lesson l ON l.id = lp.lesson_id
                     JOIN module m ON m.id = l.module_id
                    WHERE m.course_id = :courseId
                      AND lp.student_id = :studentId) AS completed_lessons,
                  (SELECT COUNT(*)
                     FROM assignment a
                    WHERE a.course_id = :courseId) AS total_assignments,
                  (SELECT COUNT(*)
                     FROM submission s
                     JOIN assignment a ON a.id = s.assignment_id
                     JOIN course c     ON c.id = a.course_id
                    WHERE a.course_id = :courseId
                      AND s.student_id = :studentId
                      AND s.grade IS NOT NULL
                      AND s.grade * 100 >= a.max_points * c.pass_mark_percent) AS passed_assignments
                """;
        return jdbc.queryForObject(sql, Map.of("studentId", studentId, "courseId", courseId),
                (rs, i) -> new CompletionStatus(rs.getLong("total_lessons"), rs.getLong("completed_lessons"),
                        rs.getLong("total_assignments"), rs.getLong("passed_assignments")));
    }

    /** Students enrolled in a course with their progress (instructor view). */
    public List<StudentInCourse> studentsOfCourse(long courseId) {
        String sql = """
                SELECT u.id, u.first_name || ' ' || u.last_name AS name, u.email, e.status, e.enrolled_at,
                       (SELECT COUNT(*)
                          FROM lesson_progress lp
                          JOIN lesson l ON l.id = lp.lesson_id
                          JOIN module m ON m.id = l.module_id
                         WHERE m.course_id = e.course_id AND lp.student_id = u.id) AS completed_lessons,
                       (SELECT COUNT(*)
                          FROM submission s
                          JOIN assignment a ON a.id = s.assignment_id
                         WHERE a.course_id = e.course_id AND s.student_id = u.id) AS submissions
                FROM enrollment e
                JOIN users u ON u.id = e.student_id
                WHERE e.course_id = :courseId
                  AND e.status <> 'DROPPED'
                ORDER BY u.last_name, u.first_name
                LIMIT 500
                """;
        return jdbc.query(sql, Map.of("courseId", courseId), (rs, i) -> new StudentInCourse(
                rs.getLong("id"), rs.getString("name"), rs.getString("email"), rs.getString("status"),
                SqlRows.instant(rs, "enrolled_at"), rs.getLong("completed_lessons"), rs.getLong("submissions")));
    }
}
