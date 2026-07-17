package com.coderisk.review;

import com.coderisk.publishing.PublishedCommentRecord;
import com.fasterxml.jackson.annotation.JsonProperty;

public record ReviewApprovalResult(
        @JsonProperty("review_run") ReviewRunRecord reviewRun,
        @JsonProperty("published_comment") PublishedCommentRecord publishedComment
) {
}
