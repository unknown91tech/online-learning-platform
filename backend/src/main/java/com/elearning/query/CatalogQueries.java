package com.elearning.query;

import com.elearning.common.PageResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Hand-written SQL for the course catalog: search + filter + sort + paging, with a join to the
 * instructor and aggregated enrollment / lesson counts.
 *
 * All user input goes into named parameters (no SQL injection). The ORDER BY can't be a parameter,
 * so it is chosen from a fixed whitelist.
 */
@Repository
public class CatalogQueries {

    public record CourseSummary(long id, String title, String description, String category,
                                LocalDate startDate, LocalDate endDate, long instructorId, String instructorName,
                                long enrollmentCount, long lessonCount) {
    }

    private static final Map<String, String> SORTS = Map.of(
            "title", "c.title ASC, c.id ASC",
            "newest", "c.start_date DESC, c.id DESC",
            "startDate", "c.start_date ASC, c.id ASC",
            "popular", "enrollment_count DESC, c.title ASC");

    private final NamedParameterJdbcTemplate jdbc;

    public CatalogQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public PageResult<CourseSummary> search(String search, String category, String sort, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE c.archived = FALSE");   // archived courses are not offered
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (search != null && !search.isBlank()) {
            where.append(" AND (c.title ILIKE :q OR c.description ILIKE :q OR u.last_name ILIKE :q)");
            params.addValue("q", SqlRows.likePattern(search));
        }
        if (category != null && !category.isBlank()) {
            where.append(" AND c.category = :category");
            params.addValue("category", category);
        }
        String orderBy = SORTS.getOrDefault(sort == null ? "" : sort, SORTS.get("title"));
        params.addValue("limit", size).addValue("offset", (long) page * size);

        String sql = """
                SELECT c.id, c.title, c.description, c.category, c.start_date, c.end_date,
                       u.id AS instructor_id,
                       u.first_name || ' ' || u.last_name AS instructor_name,
                       COALESCE(ec.cnt, 0) AS enrollment_count,
                       COALESCE(lc.cnt, 0) AS lesson_count
                FROM course c
                JOIN users u ON u.id = c.instructor_id
                LEFT JOIN (SELECT course_id, COUNT(*) AS cnt
                           FROM enrollment
                           WHERE status <> 'DROPPED'
                           GROUP BY course_id) ec ON ec.course_id = c.id
                LEFT JOIN (SELECT m.course_id, COUNT(l.id) AS cnt
                           FROM module m
                           JOIN lesson l ON l.module_id = m.id
                           GROUP BY m.course_id) lc ON lc.course_id = c.id
                """ + where + " ORDER BY " + orderBy + " LIMIT :limit OFFSET :offset";

        List<CourseSummary> items = jdbc.query(sql, params, (rs, i) -> new CourseSummary(
                rs.getLong("id"), rs.getString("title"), rs.getString("description"), rs.getString("category"),
                SqlRows.date(rs, "start_date"), SqlRows.date(rs, "end_date"),
                rs.getLong("instructor_id"), rs.getString("instructor_name"),
                rs.getLong("enrollment_count"), rs.getLong("lesson_count")));

        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM course c JOIN users u ON u.id = c.instructor_id" + where, params, Long.class);
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    public long countActiveEnrollments(long courseId) {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM enrollment WHERE course_id = :id AND status <> 'DROPPED'",
                Map.of("id", courseId), Long.class);
        return count == null ? 0 : count;
    }
}
