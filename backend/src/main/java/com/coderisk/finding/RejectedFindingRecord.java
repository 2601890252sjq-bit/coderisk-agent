package com.coderisk.finding;

import com.coderisk.review.RiskLevel;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record RejectedFindingRecord(
        UUID id,
        @JsonProperty("review_run_id") UUID reviewRunId,
        String title,
        RiskLevel severity,
        FindingCategory category,
        String description,
        String recommendation,
        double confidence,
        @JsonProperty("rejection_reason") String rejectionReason,
        @JsonProperty("affected_files") List<String> affectedFiles,
        @JsonProperty("evidence_ids") List<UUID> evidenceIds
) {
    public RejectedFindingRecord withReviewRunId(UUID reviewRunId) {
        return new RejectedFindingRecord(
                id,
                reviewRunId,
                title,
                severity,
                category,
                description,
                recommendation,
                confidence,
                rejectionReason,
                affectedFiles,
                evidenceIds
        );
    }
}
