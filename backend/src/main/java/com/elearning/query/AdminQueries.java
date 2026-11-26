package com.elearning.query;

import com.elearning.common.PageResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hand-written queries for the admin area: user search/filter/sort and platform statistics. */
@Repository
public class AdminQueries {

    public record UserRow(long id, String role, String firstName, String lastName, String email,
                          boolean activated, Instant createdAt, long enrollments) {
    }

    /** Lightweight student record used by the in-memory search benchmark. */
    public record StudentRecord(long id, String firstName, String lastName, String email) {
    }

    private static final Map<String, String> SORTS = Map.of(
            "name", "u.last_name ASC, u.first_name ASC, u.id ASC",
            "email", "u.email ASC",
            "newest", "u.created_at DESC, u.id DESC",
            "enrollments", "enrollments DESC, u.last_name ASC");

    private final NamedParameterJdbcTemplate jdbc;

    public AdminQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public PageResult<UserRow> searchUsers(String search, String role, String sort, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (search != null && !search.isBlank()) {
            where.append(" AND (u.first_name ILIKE :q OR u.last_name ILIKE :q OR u.email ILIKE :q)");
            params.addValue("q", SqlRows.likePattern(search));
        }
        if (role != null && !role.isBlank()) {
            where.append(" AND u.role = :role");
            params.addValue("role", role.toUpperCase());
        }
        params.addValue("limit", size).addValue("offset", (long) page * size);
        String orderBy = SORTS.getOrDefault(sort == null ? "" : sort, SORTS.get("name"));

        String sql = """
                SELECT u.id, u.role, u.first_name, u.last_name, u.email,
                       (u.password_hash IS NOT NULL) AS activated, u.created_at,
                       COALESCE(ec.cnt, 0) AS enrollments
                FROM users u
                LEFT JOIN (SELECT student_id, COUNT(*) AS cnt
                           FROM enrollment
                           GROUP BY student_id) ec ON ec.student_id = u.id
                """ + where + " ORDER BY " + orderBy + " LIMIT :limit OFFSET :offset";

        List<UserRow> items = jdbc.query(sql, params, (rs, i) -> new UserRow(
                rs.getLong("id"), rs.getString("role"), rs.getString("first_name"), rs.getString("last_name"),
                rs.getString("email"), rs.getBoolean("activated"), SqlRows.instant(rs, "created_at"),
                rs.getLong("enrollments")));
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM users u" + where, params, Long.class);
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    public Map<String, Long> platformCounts() {
        String sql = """
                SELECT
                  (SELECT COUNT(*) FROM users WHERE role = 'STUDENT')    AS students,
                  (SELECT COUNT(*) FROM users WHERE role = 'INSTRUCTOR') AS instructors,
                  (SELECT COUNT(*) FROM users WHERE role = 'ADMIN')      AS admins,
                  (SELECT COUNT(*) FROM course)                         AS courses,
                  (SELECT COUNT(*) FROM module)                         AS modules,
                  (SELECT COUNT(*) FROM lesson)                         AS lessons,
                  (SELECT COUNT(*) FROM assignment)                     AS assignments,
                  (SELECT COUNT(*) FROM enrollment)                     AS enrollments,
                  (SELECT COUNT(*) FROM submission)                     AS submissions,
                  (SELECT COUNT(*) FROM certificate)                    AS certificates
                """;
        return jdbc.queryForObject(sql, Map.of(), (rs, i) -> {
            Map<String, Long> counts = new LinkedHashMap<>();
            int columns = rs.getMetaData().getColumnCount();
            for (int c = 1; c <= columns; c++) {
                counts.put(rs.getMetaData().getColumnLabel(c), rs.getLong(c));
            }
            return counts;
        });
    }

    public List<StudentRecord> allStudents() {
        return jdbc.query("SELECT id, first_name, last_name, email FROM users WHERE role = 'STUDENT'",
                (rs, i) -> new StudentRecord(rs.getLong("id"), rs.getString("first_name"),
                        rs.getString("last_name"), rs.getString("email")));
    }
}
