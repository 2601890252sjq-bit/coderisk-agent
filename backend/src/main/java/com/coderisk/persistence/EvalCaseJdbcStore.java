package com.coderisk.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class EvalCaseJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public EvalCaseJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UUID create(UUID reviewRunId, UUID findingId, String notes) {
        UUID evalCaseId = UUID.randomUUID();
        jdbcTemplate.update(
                "insert into eval_cases (id, review_run_id, finding_id, notes) values (?, ?, ?, ?)",
                evalCaseId,
                reviewRunId,
                findingId,
                notes
        );
        return evalCaseId;
    }
}
