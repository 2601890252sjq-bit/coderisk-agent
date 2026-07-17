package com.coderisk.approval;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PublishFindingCommentRequest(
        @JsonProperty("comment_type") String commentType,
        @JsonProperty("comment_override") String commentOverride
) {
}
