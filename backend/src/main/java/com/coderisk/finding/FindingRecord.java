package com.coderisk.finding;

import com.coderisk.review.RiskLevel;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record FindingRecord(
        UUID id,
        @JsonProperty("review_run_id") UUID reviewRunId,
        String title,
        RiskLevel severity,
        FindingCategory category,
        String description,
        String recommendation,
        double confidence,
        @JsonProperty("approval_status") ApprovalStatus approvalStatus,
        @JsonProperty("affected_files") List<String> affectedFiles,
        @JsonProperty("evidence_ids") List<UUID> evidenceIds,
        @JsonProperty("requires_human_approval") boolean requiresHumanApproval,
        @JsonProperty("published_comment_id") UUID publishedCommentId,
        @JsonProperty("approved_by") String approvedBy,
        @JsonProperty("approved_at") OffsetDateTime approvedAt,
        @JsonProperty("approval_comment") String approvalComment
) {
    public FindingRecord withReviewRunId(UUID reviewRunId) {
        return new FindingRecord(
                id,
                reviewRunId,
                title,
                severity,
                category,
                description,
                recommendation,
                confidence,
                approvalStatus,
                affectedFiles,
                evidenceIds,
                requiresHumanApproval,
                publishedCommentId,
                approvedBy,
                approvedAt,
                approvalComment
        );
    }

    public FindingRecord withApproval(ApprovalStatus status, String approvedBy, OffsetDateTime approvedAt, String comment) {
        return new FindingRecord(
                id,
                reviewRunId,
                title,
                severity,
                category,
                description,
                recommendation,
                confidence,
                status,
                affectedFiles,
                evidenceIds,
                requiresHumanApproval,
                publishedCommentId,
                approvedBy,
                approvedAt,
                comment
        );
    }

    public FindingRecord withPublishedCommentId(UUID publishedCommentId) {
        return new FindingRecord(
                id,
                reviewRunId,
                title,
                severity,
                category,
                description,
                recommendation,
                confidence,
                approvalStatus,
                affectedFiles,
                evidenceIds,
                requiresHumanApproval,
                publishedCommentId,
                approvedBy,
                approvedAt,
                approvalComment
        );
    }
}
