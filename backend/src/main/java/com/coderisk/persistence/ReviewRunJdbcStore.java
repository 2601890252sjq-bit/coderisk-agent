package com.coderisk.persistence;

import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.ReviewRunStatus;
import com.coderisk.review.RiskLevel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class ReviewRunJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public ReviewRunJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(ReviewRunRecord reviewRun) {
        jdbcTemplate.update(
                """
                        insert into review_runs (
                            id, pull_request_id, status, trigger_type, risk_score, risk_level, created_at
                        ) values (?, ?, ?, ?, ?, ?, ?)
                        """,
                reviewRun.id(),
                reviewRun.pullRequestId(),
                reviewRun.status().name(),
                reviewRun.triggerType(),
                reviewRun.riskScore(),
                reviewRun.riskLevel().name(),
                reviewRun.createdAt()
        );
    }

    public ReviewRunRecord get(UUID id) {
        List<ReviewRunRecord> reviewRuns = jdbcTemplate.query(
                """
                        select id, pull_request_id, status, trigger_type, risk_score, risk_level, created_at
                        from review_runs
                        where id = ?
                        """,
                this::mapRow,
                id
        );
        if (reviewRuns.isEmpty()) {
            throw new IllegalArgumentException("Review run not found: " + id);
        }
        return reviewRuns.get(0);
    }

    public void updateStatus(UUID id, ReviewRunStatus status) {
        int updatedRows = jdbcTemplate.update(
                "update review_runs set status = ? where id = ?",
                status.name(),
                id
        );
        if (updatedRows == 0) {
            throw new IllegalArgumentException("Review run not found: " + id);
        }
    }

    public void updateResult(UUID id, ReviewRunStatus status, int riskScore, RiskLevel riskLevel) {
        int updatedRows = jdbcTemplate.update(
                "update review_runs set status = ?, risk_score = ?, risk_level = ? where id = ?",
                status.name(),
                riskScore,
                riskLevel.name(),
                id
        );
        if (updatedRows == 0) {
            throw new IllegalArgumentException("Review run not found: " + id);
        }
    }

    private ReviewRunRecord mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new ReviewRunRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("pull_request_id", UUID.class),
                ReviewRunStatus.valueOf(resultSet.getString("status")),
                resultSet.getString("trigger_type"),
                resultSet.getInt("risk_score"),
                RiskLevel.valueOf(resultSet.getString("risk_level")),
                resultSet.getObject("created_at", OffsetDateTime.class)
        );
    }
}
