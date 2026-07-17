package com.coderisk.finding;

import com.coderisk.rag.EvidenceCard;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record FindingDetail(
        UUID id,
        @JsonProperty("review_run_id") UUID reviewRunId,
        String title,
        @JsonProperty("severity") String severity,
        String category,
        String description,
        String recommendation,
        double confidence,
        @JsonProperty("affected_files") List<String> affectedFiles,
        @JsonProperty("evidence_ids") List<UUID> evidenceIds,
        @JsonProperty("approval_status") String approvalStatus,
        @JsonProperty("requires_human_approval") boolean requiresHumanApproval,
        List<EvidenceCard> evidence
) {
    public static FindingDetail from(FindingRecord finding, List<EvidenceCard> evidenceCards) {
        return new FindingDetail(
                finding.id(),
                finding.reviewRunId(),
                finding.title(),
                finding.severity().name(),
                finding.category().name().toLowerCase(),
                finding.description(),
                finding.recommendation(),
                finding.confidence(),
                finding.affectedFiles(),
                finding.evidenceIds(),
                finding.approvalStatus().name().toLowerCase(),
                finding.requiresHumanApproval(),
                evidenceCards
        );
    }
}
