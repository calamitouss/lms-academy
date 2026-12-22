package com.route.lms.report.dao;

import com.route.lms.report.dto.CohortReportRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Plain JDBC, no JPA. The ? sends the value separately from the SQL, so it can never change the query. */
@Repository
@RequiredArgsConstructor
public class CohortReportDao {

    private static final String SQL = """
            SELECT cohort_id, course_title, cohort_name,
                   SUM(enrolled_count) AS enrolled,
                   SUM(passed_count) AS passed,
                   MAX(average_final_grade) AS average_grade
            FROM cohort_report_view
            GROUP BY cohort_id, course_title, cohort_name
            HAVING SUM(enrolled_count) >= ?
            ORDER BY enrolled DESC, cohort_id
            """;

    private static final RowMapper<CohortReportRow> ROW_MAPPER = (rs, rowNumber) -> new CohortReportRow(
            rs.getLong("cohort_id"),
            rs.getString("course_title"),
            rs.getString("cohort_name"),
            rs.getInt("enrolled"),
            rs.getInt("passed"),
            rs.getBigDecimal("average_grade"));

    private final JdbcTemplate jdbcTemplate;

    public List<CohortReportRow> findCohorts(int minEnrollments) {
        return jdbcTemplate.query(SQL, ROW_MAPPER, minEnrollments);
    }
}
