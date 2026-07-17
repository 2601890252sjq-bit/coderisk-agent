package com.coderisk.vcs.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GithubPullRequestResponse(
        int number,
        String title,
        String body,
        GithubUserResponse user,
        GithubRefResponse base,
        GithubRefResponse head
) {
}

@JsonIgnoreProperties(ignoreUnknown = true)
record GithubUserResponse(String login) {
}

@JsonIgnoreProperties(ignoreUnknown = true)
record GithubRefResponse(String ref, String sha) {
}
