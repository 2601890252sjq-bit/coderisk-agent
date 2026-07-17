package com.coderisk.persistence;

import com.coderisk.finding.ApprovalStatus;
import com.coderisk.finding.FindingCategory;
import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.RejectedFindingRecord;
import com.coderisk.review.RiskLevel;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public class FindingJdbcStore {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public FindingJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void saveAll(Collection<FindingRecord> findings) {
        findings.forEach(this::save);
    }

    public void saveRejectedAll(Collection<RejectedFindingRecord> rejectedFindings) {
        rejectedFindings.forEach(this::saveRejected);
    }

    public List<FindingRecord> listByReviewRun(UUID reviewRunId) {
        return jdbcTemplate.query(
                """
                        select id, review_run_id, title, severity, category, description, recommendation,
                               confidence, approval_status, affected_files_json, requires_human_approval,
                               published_comment_id, approved_by, approved_at, approval_comment
                        from findings
                        where review_run_id = ?
                        order by created_at
                        """,
                this::mapFindingRow,
                reviewRunId
        );
    }

    public FindingRecord get(UUID findingId) {
        List<FindingRecord> findings = jdbcTemplate.query(
                """
                        select id, review_run_id, title, severity, category, description, recommendation,
                               confidence, approval_status, affected_files_json, requires_human_approval,
                               published_comment_id, approved_by, approved_at, approval_comment
                        from findings
                        where id = ?
                        """,
                this::mapFindingRow,
                findingId
        );
        if (findings.isEmpty()) {
            throw new IllegalArgumentException("Finding not found: " + findingId);
        }
        return findings.get(0);
    }

    public List<UUID> listEvidenceIds(UUID findingId) {
        return jdbcTemplate.query(
                "select evidence_card_id from finding_evidence where finding_id = ?",
                (resultSet, rowNumber) -> resultSet.getObject("evidence_card_id", UUID.class),
                findingId
        );
    }

    private void save(FindingRecord finding) {
        jdbcTemplate.update(
                """
                        insert into findings (
                            id, review_run_id, title, severity, category, description, recommendation,
                            confidence, approval_status, affected_files_json, requires_human_approval,
                            published_comment_id, approved_by, approved_at, approval_comment
                        ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                finding.id(),
                finding.reviewRunId(),
                finding.title(),
                finding.severity().name(),
                finding.category().name(),
                finding.description(),
                finding.recommendation(),
                finding.confidence(),
                finding.approvalStatus().name(),
                writeJson(finding.affectedFiles()),
                finding.requiresHumanApproval(),
                finding.publishedCommentId(),
                finding.approvedBy(),
                finding.approvedAt(),
                finding.approvalComment()
        );

        finding.evidenceIds().forEach(evidenceId -> jdbcTemplate.update(
                "insert into finding_evidence (finding_id, evidence_card_id) values (?, ?)",
                finding.id(),
                evidenceId
        ));
    }

    private void saveRejected(RejectedFindingRecord rejectedFinding) {
        jdbcTemplate.update(
                """
                        insert into rejected_findings (
                            id, review_run_id, title, severity, category, description, recommendation,
                            confidence, rejection_reason, affected_files_json, evidence_ids_json
                        ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                rejectedFinding.id(),
                rejectedFinding.reviewRunId(),
                rejectedFinding.title(),
                rejectedFinding.severity().name(),
                rejectedFinding.category().name(),
                rejectedFinding.description(),
                rejectedFinding.recommendation(),
                rejectedFinding.confidence(),
                rejectedFinding.rejectionReason(),
                writeJson(rejectedFinding.affectedFiles()),
                writeJson(rejectedFinding.evidenceIds())
        );
    }

    public void updateApproval(FindingRecord finding) {
        int updatedRows = jdbcTemplate.update(
                """
                        update findings
                        set approval_status = ?, approved_by = ?, approved_at = ?, approval_comment = ?
                        where id = ?
                        """,
                finding.approvalStatus().name(),
                finding.approvedBy(),
                finding.approvedAt(),
                finding.approvalComment(),
                finding.id()
        );
        if (updatedRows == 0) {
            throw new IllegalArgumentException("Finding not found: " + finding.id());
        }
    }

    public void updatePublishedCommentId(UUID findingId, UUID publishedCommentId) {
        int updatedRows = jdbcTemplate.update(
                "update findings set published_comment_id = ? where id = ?",
                publishedCommentId,
                findingId
        );
        if (updatedRows == 0) {
            throw new IllegalArgumentException("Finding not found: " + findingId);
        }
    }

    private FindingRecord mapFindingRow(ResultSet resultSet, int rowNumber) throws SQLException {
        UUID findingId = resultSet.getObject("id", UUID.class);
        return new FindingRecord(
                findingId,
                resultSet.getObject("review_run_id", UUID.class),
                resultSet.getString("title"),
                RiskLevel.valueOf(resultSet.getString("severity")),
                FindingCategory.valueOf(resultSet.getString("category")),
                resultSet.getString("description"),
                resultSet.getString("recommendation"),
                resultSet.getDouble("confidence"),
                ApprovalStatus.valueOf(resultSet.getString("approval_status")),
                readStringList(resultSet.getString("affected_files_json")),
                listEvidenceIds(findingId),
                resultSet.getBoolean("requires_human_approval"),
                resultSet.getObject("published_comment_id", UUID.class),
                resultSet.getString("approved_by"),
                resultSet.getObject("approved_at", java.time.OffsetDateTime.class),
                resultSet.getString("approval_comment")
        );
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize JSON value.", exception);
        }
    }

    private List<String> readStringList(String value) {
        try {
            return objectMapper.readValue(value, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize JSON list.", exception);
        }
    }
}
