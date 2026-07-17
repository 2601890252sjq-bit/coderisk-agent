package com.coderisk.review;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReviewRunStatusEvent(
        UUID id,
        @JsonProperty("review_run_id") UUID reviewRunId,
        ReviewRunStatus status,
        @JsonProperty("created_at") OffsetDateTime createdAt
) {
}
