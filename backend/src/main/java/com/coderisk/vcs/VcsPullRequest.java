package com.coderisk.vcs;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record VcsPullRequest(
        int number,
        String title,
        String description,
        String author,
        @JsonProperty("base_branch") String baseBranch,
        @JsonProperty("head_branch") String headBranch,
        @JsonProperty("base_sha") String baseSha,
        @JsonProperty("head_sha") String headSha,
        @JsonProperty("ci_passed") boolean ciPassed,
        @JsonProperty("changed_files") List<VcsChangedFile> changedFiles
) {
}
