package com.coderisk.feedback;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record FeedbackRecord(
        UUID id,
        @JsonProperty("finding_id") UUID findingId,
        String label,
        String comment,
        @JsonProperty("eval_case_id") UUID evalCaseId,
        @JsonProperty("created_at") OffsetDateTime createdAt
) {
}
