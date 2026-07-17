package com.coderisk.vcs.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GithubCommentResponse(
        long id,
        @JsonProperty("html_url") String htmlUrl
) {
}
