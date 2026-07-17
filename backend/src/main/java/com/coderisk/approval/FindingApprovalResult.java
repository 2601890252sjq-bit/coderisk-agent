package com.coderisk.approval;

import com.coderisk.finding.FindingRecord;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record FindingApprovalResult(
        UUID id,
        @JsonProperty("approval_status") String approvalStatus,
        @JsonProperty("approved_by") String approvedBy,
        @JsonProperty("approved_at") OffsetDateTime approvedAt,
        String comment
) {
    public static FindingApprovalResult from(FindingRecord finding) {
        return new FindingApprovalResult(
                finding.id(),
                finding.approvalStatus().toJson(),
                finding.approvedBy(),
                finding.approvedAt(),
                finding.approvalComment()
        );
    }
}
