package com.coderisk.approval;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record PublishFindingCommentResult(
        @JsonProperty("finding_id") UUID findingId,
        @JsonProperty("published_comment_id") UUID publishedCommentId,
        @JsonProperty("published_url") String publishedUrl
) {
}
