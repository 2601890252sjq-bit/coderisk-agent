package com.coderisk.approval;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApproveFindingRequest(
        String status,
        String comment,
        @JsonProperty("approved_by") String approvedBy
) {
}
