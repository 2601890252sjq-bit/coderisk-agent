package com.coderisk.publishing;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PublishedCommentRecord(
        UUID id,
        String provider,
        @JsonProperty("pull_request_id") UUID pullRequestId,
        @JsonProperty("review_run_id") UUID reviewRunId,
        @JsonProperty("finding_id") UUID findingId,
        String body,
        @JsonProperty("external_comment_id") String externalCommentId,
        @JsonProperty("external_url") String externalUrl,
        @JsonProperty("published_at") OffsetDateTime publishedAt
) {
}
