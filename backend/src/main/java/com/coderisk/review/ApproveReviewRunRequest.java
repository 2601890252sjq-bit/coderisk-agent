package com.coderisk.review;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApproveReviewRunRequest(
        @JsonProperty("approved_by") String approvedBy,
        String note
) {
}
