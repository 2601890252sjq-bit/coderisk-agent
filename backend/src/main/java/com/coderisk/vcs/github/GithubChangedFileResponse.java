package com.coderisk.vcs.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GithubChangedFileResponse(
        String filename,
        String status,
        int additions,
        int deletions,
        String patch
) {
}
