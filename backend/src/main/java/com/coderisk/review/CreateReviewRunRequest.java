package com.coderisk.review;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateReviewRunRequest(
        @JsonProperty("trigger_type") String triggerType
) {
}
