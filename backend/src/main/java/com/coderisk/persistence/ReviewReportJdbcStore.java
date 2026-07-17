package com.coderisk.persistence;

import com.coderisk.review.ReviewRunReport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ReviewReportJdbcStore {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ReviewReportJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(ReviewRunReport report) {
        jdbcTemplate.update(
                "insert into review_run_reports (review_run_id, report_json) values (?, ?)",
                report.reviewRunId(),
                writeJson(report)
        );
    }

    public ReviewRunReport get(UUID reviewRunId) {
        List<String> jsonReports = jdbcTemplate.query(
                "select report_json from review_run_reports where review_run_id = ?",
                (resultSet, rowNumber) -> resultSet.getString("report_json"),
                reviewRunId
        );
        if (jsonReports.isEmpty()) {
            throw new IllegalArgumentException("Review run report not found: " + reviewRunId);
        }
        return readReport(jsonReports.get(0));
    }

    private String writeJson(ReviewRunReport report) {
        try {
            return objectMapper.writeValueAsString(report);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize review report.", exception);
        }
    }

    private ReviewRunReport readReport(String value) {
        try {
            return objectMapper.readValue(value, ReviewRunReport.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize review report.", exception);
        }
    }
}
