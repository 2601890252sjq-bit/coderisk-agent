package com.coderisk.persistence;

import com.coderisk.feedback.FeedbackRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class FeedbackJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public FeedbackJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(FeedbackRecord feedback, boolean addToEvalDataset) {
        jdbcTemplate.update(
                """
                        insert into feedback (
                            id, finding_id, label, comment, add_to_eval_dataset, eval_case_id
                        ) values (?, ?, ?, ?, ?, ?)
                        """,
                feedback.id(),
                feedback.findingId(),
                feedback.label(),
                feedback.comment(),
                addToEvalDataset,
                feedback.evalCaseId()
        );
    }

    public FeedbackRecord get(UUID id) {
        List<FeedbackRecord> records = jdbcTemplate.query(
                "select id, finding_id, label, comment, eval_case_id, created_at from feedback where id = ?",
                this::mapRow,
                id
        );
        if (records.isEmpty()) {
            throw new IllegalArgumentException("Feedback not found: " + id);
        }
        return records.get(0);
    }

    public List<FeedbackRecord> listByReviewRun(UUID reviewRunId) {
        return jdbcTemplate.query(
                """
                        select f.id, f.finding_id, f.label, f.comment, f.eval_case_id, f.created_at
                        from feedback f
                        join findings fi on fi.id = f.finding_id
                        where fi.review_run_id = ?
                        order by f.created_at
                        """,
                this::mapRow,
                reviewRunId
        );
    }

    public Map<String, Integer> countByLabel(UUID reviewRunId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                        select f.label as label, count(*) as total
                        from feedback f
                        join findings fi on fi.id = f.finding_id
                        where fi.review_run_id = ?
                        group by f.label
                        """,
                reviewRunId
        );
        Map<String, Integer> counts = new HashMap<>();
        for (Map<String, Object> row : rows) {
            counts.put(String.valueOf(row.get("label")), ((Number) row.get("total")).intValue());
        }
        return counts;
    }

    private FeedbackRecord mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new FeedbackRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("finding_id", UUID.class),
                resultSet.getString("label"),
                resultSet.getString("comment"),
                resultSet.getObject("eval_case_id", UUID.class),
                resultSet.getObject("created_at", OffsetDateTime.class)
        );
    }
}
