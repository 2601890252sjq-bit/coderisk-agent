package com.coderisk.feedback;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;
import java.util.UUID;

public record FeedbackSummary(
        @JsonProperty("review_run_id") UUID reviewRunId,
        int total,
        @JsonProperty("by_label") Map<String, Integer> byLabel
) {
}
