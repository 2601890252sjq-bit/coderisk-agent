package com.coderisk.persistence;

import com.coderisk.review.ReviewRunStatus;
import com.coderisk.review.ReviewRunStatusEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class ReviewRunStatusEventJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public ReviewRunStatusEventJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(UUID reviewRunId, ReviewRunStatus status) {
        jdbcTemplate.update(
                "insert into review_run_status_events (id, review_run_id, status) values (?, ?, ?)",
                UUID.randomUUID(),
                reviewRunId,
                status.name()
        );
    }

    public List<ReviewRunStatusEvent> listByReviewRun(UUID reviewRunId) {
        return jdbcTemplate.query(
                """
                        select id, review_run_id, status, created_at
                        from review_run_status_events
                        where review_run_id = ?
                        order by created_at
                        """,
                this::mapRow,
                reviewRunId
        );
    }

    private ReviewRunStatusEvent mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new ReviewRunStatusEvent(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("review_run_id", UUID.class),
                ReviewRunStatus.valueOf(resultSet.getString("status")),
                resultSet.getObject("created_at", OffsetDateTime.class)
        );
    }
}
