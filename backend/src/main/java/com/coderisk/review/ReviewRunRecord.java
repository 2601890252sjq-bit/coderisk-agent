package com.coderisk.review;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReviewRunRecord(
        UUID id,
        @JsonProperty("pull_request_id") UUID pullRequestId,
        ReviewRunStatus status,
        @JsonProperty("trigger_type") String triggerType,
        @JsonProperty("risk_score") int riskScore,
        @JsonProperty("risk_level") RiskLevel riskLevel,
        @JsonProperty("created_at") OffsetDateTime createdAt
) {
}
